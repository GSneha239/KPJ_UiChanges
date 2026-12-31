package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Controls shared by the Inventory &gt; Purchase screens of the new nHIS UI (menu, dropdowns, item search popup, Save). */
public class PurchaseUi {

    public final Page page;
    private final NewUi ui;

    /** What the server answered to the last Save / Approve (status, path, start of the body). */
    public String lastHttp = "";
    /** What happened on the last Save / Approve click. */
    public String lastDiagnostics = "";

    public PurchaseUi(Page page) { this.page = page; this.ui = new NewUi(page); }

    public void pause(int millis) { page.waitForTimeout(millis); }

    /** The first line of an error; for Playwright's multi-line "Error {" messages, the text of its message= line. */
    public static String firstLine(Exception e) {
        String all = String.valueOf(e.getMessage());
        String first = all.split("\\R")[0];
        Matcher inner = Pattern.compile("message='([^\\r\\n']+)").matcher(all);
        return first.trim().endsWith("{") && inner.find() ? inner.group(1) : first;
    }

    public static String clean(String s) { return s == null ? "" : s.replaceAll("\\s+", " ").trim(); }

    // ---- navigation ----------------------------------------------------------------------------------------------

    /** Side menu: Inventory &gt; Purchase &gt; the link. Falls back to opening the route. */
    public boolean open(String route) { return open("Inventory", "Purchase", route); }

    /** Side menu: {@code top} &gt; {@code group} (empty when the link is directly under top) &gt; the link. */
    public boolean open(String top, String group, String route) {
        dismissPrompt();
        try {
            Locator link = page.locator("aside a[href='" + route + "']");
            if (link.count() == 0 || !link.first().isVisible()) {
                Locator parent = page.locator("aside button").filter(new Locator.FilterOptions().setHasText(top)).first();
                Locator child = group.isEmpty() ? parent : page.locator("aside button")
                        .filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + group + "\\s*$"))).first();
                if (group.isEmpty() || child.count() == 0 || !child.isVisible()) parent.click(new Locator.ClickOptions().setTimeout(6000));
                if (!group.isEmpty() && (link.count() == 0 || !link.first().isVisible())) child.click(new Locator.ClickOptions().setTimeout(6000));
            }
            link.first().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForURL(u -> u.endsWith(route) || u.contains(route + "?"), new Page.WaitForURLOptions().setTimeout(10000));
        } catch (Exception e) {
            System.out.println("PurchaseUi: menu -> " + route + " failed (" + firstLine(e) + "); opening by route");
            ui.go(route);
        }
        dismissPrompt();
        pause(2500);
        return page.url().contains(route);
    }

    /** Opens a screen that sits deeper in the menu: expands each level that is closed (the menu closes itself after a click), then clicks the link. */
    public boolean openNested(String route, String... levels) {
        dismissPrompt();
        Locator link = page.locator("aside a[href='" + route + "']");
        try {
            for (String level : levels) {
                if (link.count() > 0 && link.first().isVisible()) break;
                Locator group = page.locator("aside button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + level + "\\s*\\d*\\s*$"))).first();
                group.waitFor(new Locator.WaitForOptions().setTimeout(6000));
                if (!"true".equals(group.getAttribute("aria-expanded"))) group.click(new Locator.ClickOptions().setTimeout(6000));
                pause(900);
            }
            link.first().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForURL(u -> u.contains(route), new Page.WaitForURLOptions().setTimeout(15000));
        } catch (Exception e) {
            System.out.println("PurchaseUi: menu -> " + String.join(" > ", levels) + " failed: " + firstLine(e));
            return false;
        }
        dismissPrompt();
        pause(2500);
        return page.url().contains(route);
    }

    /** "Reload page — you will be logged out?" can appear on navigation: always No. */
    public void dismissPrompt() {
        try {
            Locator no = page.locator("[role=alertdialog]:visible button:text-is('No'), [role=dialog]:visible button:text-is('No')");
            if (no.count() > 0) { no.first().click(); pause(700); }
        } catch (Exception ignore) { }
    }

    public String menuDump() {
        return String.valueOf(page.evaluate("() => [...document.querySelectorAll('aside a[href^=\"/inventory/\"]')]"
                + ".map(a=>a.textContent.replace(/\\s+/g,' ').trim()+' '+a.getAttribute('href')).join(', ')"));
    }

    // ---- reading ---------------------------------------------------------------------------------------------------

    /** Labels, buttons and named inputs of the top dialog if one is open, else of the screen. */
    public String describe() {
        return String.valueOf(page.evaluate("() => { const vis=e=>e.getClientRects().length>0;"
                + " const d=[...document.querySelectorAll('[role=dialog]')].filter(vis).filter(x=>x.innerText.trim()).pop();"
                + " const box=d||document.querySelector('main'); if(!box) return '';"
                + " return [...box.querySelectorAll('label,button,input[aria-label]')].filter(vis)"
                + "  .map(e=>(e.getAttribute('aria-label')||e.textContent||'').replace(/\\s+/g,' ').trim()).filter(t=>t&&!t.startsWith('Filter')).slice(0,45).join(' | '); }"));
    }

    /**
     * The go-ahead button of a "Do you want to ...?" confirmation (its other button is "No"), named after the action:
     * Yes, Save, Approve... The "Reload page" prompt is never answered here: its Yes logs the user out.
     */
    public Locator confirmYes() {
        Locator dialogs = page.locator("[role=alertdialog]:visible, [role=dialog]:visible")
                .filter(new Locator.FilterOptions().setHasNotText("Reload page"));
        Locator yesNo = dialogs.filter(new Locator.FilterOptions().setHas(page.locator("button:text-is('No'), button:text-is('NO')")));
        // PO approval asks "Are you sure want to Approve ALL PO?" with Cancel / OK
        Locator okCancel = dialogs.filter(new Locator.FilterOptions().setHas(page.locator("button:text-is('Cancel')"))
                .setHasText(Pattern.compile("are you sure", Pattern.CASE_INSENSITIVE)));
        return yesNo.or(okCancel)
                .locator("button")
                .filter(new Locator.FilterOptions().setHasText(
                        Pattern.compile("^\\s*(yes|ok|save|approve|reject|modify|confirm|submit)( pr| po)?\\s*$", Pattern.CASE_INSENSITIVE)))
                .last();
    }

    public Locator button(String text) {
        // the regex runs in the browser, which has no \Q..\E: escape each special character instead
        String literal = text.replaceAll("([\\\\^$.|?*+()\\[\\]{}])", "\\\\$1");
        return page.locator("main button:visible").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^\\s*" + literal + "\\s*$", Pattern.CASE_INSENSITIVE))).first();
    }

    /** Waits for a button of the screen to show: the list renders a little after the address changes. */
    public boolean ready(String buttonText) {
        try { button(buttonText).waitFor(new Locator.WaitForOptions().setTimeout(30000)); return true; }
        catch (Exception e) { return false; }
    }

    public Locator dialog(String containing) {
        return page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHas(page.locator(containing))).last();
    }

    public Locator options() { return page.locator("[role=option]:visible"); }

    public String popups() { return ui.popups(); }

    // ---- dropdowns ---------------------------------------------------------------------------------------------------

    private Locator combo(String id) { return page.locator("p-select:has(#" + id + "), p-multiselect:has(#" + id + "), #" + id).first(); }

    /** Clicks a dropdown; when something lies over it (the bar at the bottom, a message), it is moved to the middle and clicked again. */
    private boolean clickBox(Locator box) {
        try { box.click(new Locator.ClickOptions().setTimeout(5000)); return true; }
        catch (Exception first) {
            Matcher over = Pattern.compile("[^\\n]*intercepts pointer events").matcher(String.valueOf(first.getMessage()));
            System.out.println("PurchaseUi: dropdown not clickable, trying again - " + (over.find() ? clean(over.group()) : firstLine(first)));
        }
        try {
            box.evaluate("e => e.scrollIntoView({block: 'center'})");
            pause(800);
            box.click(new Locator.ClickOptions().setTimeout(5000));
            return true;
        } catch (Exception second) {
            try { box.evaluate("e => e.click()"); return true; } catch (Exception e) { return false; }
        }
    }

    private boolean openCombo(Locator box) {
        for (int attempt = 0; attempt < 3; attempt++) {
            if (options().count() > 0) { page.keyboard().press("Escape"); pause(600); }
            if (!clickBox(box)) continue;
            try { options().first().waitFor(new Locator.WaitForOptions().setTimeout(8000)); return true; }
            catch (Exception e) { page.keyboard().press("Escape"); pause(600); }
        }
        return false;
    }

    /**
     * Picks from a PrimeNG or native dropdown: the first option containing one of {@code wanted}, else the
     * {@code index}-th real option (placeholders skipped). Returns the chosen text, or "" when nothing could be picked.
     */
    public String choose(String id, int index, String... wanted) {
        try {
            Locator nativeSelect = page.locator("select#" + id);
            if (nativeSelect.count() > 0) {
                List<String> texts = nativeSelect.locator("option").allInnerTexts();
                int pick = pickIndex(texts, index, wanted);
                if (pick < 0) return "";
                nativeSelect.selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(pick));
                pause(600);
                return clean(texts.get(pick));
            }
            Locator box = combo(id);
            if (!openCombo(box)) return "";
            List<String> texts = options().allInnerTexts();
            int pick = pickIndex(texts, index, wanted);
            if (pick < 0) { page.keyboard().press("Escape"); return ""; }
            String text = clean(texts.get(pick));
            try { options().nth(pick).click(new Locator.ClickOptions().setTimeout(5000)); }
            catch (Exception e) { return chooseFarOption(id, box, text) ? text : ""; }
            pause(800);
            return text;
        } catch (Exception e) {
            System.out.println("PurchaseUi: dropdown #" + id + " - " + firstLine(e));
            try { page.keyboard().press("Escape"); } catch (Exception ignore) { }
            return "";
        }
    }

    /** An option far down a long list (Company) times out on a mouse click: open the list again and click the option itself. */
    private boolean chooseFarOption(String id, Locator box, String text) {
        if (!openCombo(box)) return false;
        Object clicked = options().evaluateAll("(all, text) => { const o = all.find(e => e.textContent.replace(/\\s+/g, ' ').trim() === text);"
                + " if (!o) return false; o.click(); return true; }", text);
        pause(800);
        boolean shown = chosen(id).contains(text);
        System.out.println("PurchaseUi: dropdown #" + id + " - \"" + text + "\" clicked directly, " + (shown ? "selected" : "NOT selected"));
        return Boolean.TRUE.equals(clicked) && shown;
    }

    private static int pickIndex(
List<String> texts, int index, String... wanted) {
        for (String w : wanted) {
            if (w == null || w.isEmpty()) continue;
            for (int i = 0; i < texts.size(); i++) if (texts.get(i).toLowerCase().contains(w.toLowerCase())) return i;
        }
        List<Integer> real = new ArrayList<>();
        for (int i = 0; i < texts.size(); i++) {
            String t = clean(texts.get(i)).replaceAll("^-+|-+$", "").trim();
            if (!t.isEmpty() && !t.equalsIgnoreCase("select") && !t.equalsIgnoreCase("--all--") && !t.equalsIgnoreCase("all")) real.add(i);
        }
        return real.isEmpty() ? -1 : real.get(Math.min(index, real.size() - 1));
    }

    /** The text a dropdown is showing now. */
    public String chosen(String id) {
        try { return clean(combo(id).innerText()); } catch (Exception e) { return ""; }
    }

    /** Ticks the {@code index}-th entry of a multi-select (e.g. Supplier) and closes the list. */
    public String chooseMulti(String id, int index, String... wanted) {
        try {
            Locator box = combo(id);
            if (!openCombo(box)) return "";
            List<String> texts = options().allInnerTexts();
            int pick = pickIndex(texts, index, wanted);
            if (pick < 0) return "";
            options().nth(pick).click();
            pause(800);
            page.keyboard().press("Escape");
            pause(600);
            return clean(texts.get(pick));
        } catch (Exception e) {
            System.out.println("PurchaseUi: multi-select #" + id + " - " + firstLine(e));
            return "";
        }
    }

    // ---- dates and list tables -------------------------------------------------------------------------------------

    /** Picks dd/MM/yyyy from the calendar (never typed); returns what the box then shows. */
    public String pickDate(String id, String ddMMyyyy) {
        try {
            ui.pickDate(id, java.time.LocalDate.parse(ddMMyyyy, java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            pause(600);
            return page.locator("#" + id).inputValue();
        } catch (Exception e) {
            return "(not picked: " + firstLine(e) + ")";
        }
    }

    /** Rows of the first list table that carry data (a checkbox or a button). */
    public Locator listRows() {
        return page.locator("main table").first().locator("tbody tr")
                .filter(new Locator.FilterOptions().setHas(page.locator("input, button")));
    }

    /** The text of the cell under the column named { head}. */
    public String cell(Locator row, String head) {
        List<String> heads = page.locator("main table").first().locator("thead th").allInnerTexts();
        for (int i = 0; i < heads.size(); i++)
            if (clean(heads.get(i)).equalsIgnoreCase(head)) return clean(row.locator("td").nth(i).innerText());
        return "";
    }

    /** Clicks Search and waits for the list to answer; returns the number of rows. */
    public int search() {
        button("Search").click();
        pause(1500);
        for (int i = 0; i < 30 && listRows().count() == 0
                && page.locator("main table").first().innerText().toLowerCase().contains("loading"); i++) pause(700);
        for (int i = 0; i < 8 && listRows().count() == 0; i++) pause(700);
        return listRows().count();
    }

    // ---- item search popup ---------------------------------------------------------------------------------------------

    public Locator picker() { return dialog("#pis-code"); }

    public boolean pickerOpen() { return picker().count() > 0; }

    public Locator pickerRows() {
        return picker().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[type=checkbox]")));
    }

    public String openPicker() {
        try {
            button("Get items").click(new Locator.ClickOptions().setTimeout(8000));
            picker().waitFor(new Locator.WaitForOptions().setTimeout(15000));
        } catch (Exception e) {
            return "the item search dialog did not open: " + firstLine(e) + " " + popups();
        }
        pause(1500);
        return "clicked Get items — the Item search dialog is open";
    }

    /** The dialog's Store: kept when the form already set it, otherwise chosen. */
    public String pickerStore(String wanted) {
        if (!pickerOpen()) return "";
        String now = chosen("pis-store");
        if (!now.isEmpty() && !now.toLowerCase().matches("^-*\\s*select.*")) return now;
        return choose("pis-store", 0, wanted, "Pharmacy Main Store", "Pharmacy");
    }

    public String enterItemName(String name) {
        try { page.locator("#pis-name").fill(name); return "Item name \"" + page.locator("#pis-name").inputValue() + "\""; }
        catch (Exception e) { return "Item name field not found: " + firstLine(e); }
    }

    public String pickerSearch() {
        try {
            picker().locator("button:text-is('Search')").first().click();
            pickerRows().first().waitFor(new Locator.WaitForOptions().setTimeout(45000));
        } catch (Exception e) {
            return "no items listed: " + firstLine(e) + " " + popups();
        }
        pause(800);
        return pickerRows().count() + " item(s) on the first page";
    }

    public int pickerRowCount() { return pickerOpen() ? pickerRows().count() : 0; }

    private String rowName(Locator row) {
        Locator cells = row.locator("td");
        return clean(cells.nth(1).innerText()) + " " + clean(cells.nth(2).innerText());
    }

    public String describeRows() {
        List<String> out = new ArrayList<>();
        Locator rows = pickerRows();
        for (int i = 0; i < Math.min(5, rows.count()); i++) out.add(rowName(rows.nth(i)));
        return rows.count() + " on the page, e.g. " + String.join("; ", out);
    }

    /** Ticks the first item; returns its code and name, or "" when it could not be ticked. */
    public String tickFirstItem() {
        try {
            Locator row = pickerRows().first();
            String name = rowName(row);
            row.locator("input[type=checkbox]").first().check();
            pause(600);
            return name;
        } catch (Exception e) {
            System.out.println("PurchaseUi: tick item - " + firstLine(e));
            return "";
        }
    }

    public boolean firstItemTicked() {
        try { return pickerOpen() && pickerRows().first().locator("input[type=checkbox]").first().isChecked(); }
        catch (Exception e) { return false; }
    }

    /** OK in the item search popup; true when the popup closed. */
    public boolean pickerOk() {
        try {
            picker().locator("button:text-is('OK'), button:text-is('Ok')").first().click();
            for (int i = 0; i < 40 && pickerOpen(); i++) pause(500);
        } catch (Exception e) {
            System.out.println("PurchaseUi: picker OK - " + firstLine(e));
        }
        pause(1000);
        return !pickerOpen();
    }

    // ---- line fields ---------------------------------------------------------------------------------------------------

    /** The first item line's input whose accessible name starts with {@code name}. */
    public Locator line(String name) { return page.locator("main tbody input[aria-label^='" + name + "'], main tbody textarea[aria-label^='" + name + "']").first(); }

    /** Fills an input and tabs out; returns what the box holds, or "(no-field)". */
    public String fill(Locator box, String value) {
        try {
            if (box.count() == 0) return "(no-field)";
            box.fill(value, new Locator.FillOptions().setTimeout(8000));
            box.press("Tab");
            pause(300);
            return box.inputValue();
        } catch (Exception e) {
            return "(no-field)";
        }
    }

    // ---- terms and condition dialog ----------------------------------------------------------------------------------

    public Locator termsDialog() { return dialog("#ptc-pay"); }

    public boolean termsOpen() { return termsDialog().count() > 0; }

    public String openTerms(String buttonText) {
        try {
            button(buttonText).click();
            termsDialog().waitFor(new Locator.WaitForOptions().setTimeout(20000));
            pause(1500);
            return "clicked \"" + buttonText + "\" — the dialog is open";
        } catch (Exception e) {
            return "the Terms and Condition dialog did not open: " + firstLine(e);
        }
    }

    /** A terms entry not yet in the dialog's list. */
    public String chooseTerm() {
        int listed = termsDialog().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("button"))).count();
        return choose("ptc-tc", listed);
    }

    public String addTerm(String term) {
        try {
            termsDialog().locator("button:text-is('Add')").first().click();
            pause(1000);
            int rows = termsDialog().locator("tbody tr").filter(new Locator.FilterOptions().setHasText(term)).count();
            return rows > 0 ? "clicked \"Add\" — the term is in the list" : "Add did not list the term " + popups();
        } catch (Exception e) {
            return "Add failed: " + firstLine(e);
        }
    }

    public String okTerms() {
        try {
            termsDialog().locator("button:text-is('Ok'), button:text-is('OK')").first().click();
            pause(1500);
            return !termsOpen() ? "clicked \"Ok\" — the dialog closed" : "Ok did not close the dialog " + popups();
        } catch (Exception e) {
            return "Ok failed: " + firstLine(e);
        }
    }

    // ---- save / approve ----------------------------------------------------------------------------------------------

    /** A success message, judged strictly. */
    public static boolean isSuccess(String toast) {
        if (toast == null || toast.isBlank()) return false;
        String t = toast.toLowerCase();
        if (t.contains("already") || t.contains("please") || t.contains("error") || t.contains("not ") || t.contains("fail")) return false;
        return t.contains("success") || t.contains("saved") || t.contains("added") || t.contains("inserted")
                || t.contains("updated") || t.contains("generated") || t.contains("created") || t.contains("approved") || t.contains("rejected");
    }

    /** Clicks a button that writes (Save / Approve), answers a Yes confirmation and returns the screen's message. */
    public String submit(Locator button) {
        watchToasts();
        final List<String> http = new java.util.concurrent.CopyOnWriteArrayList<>();
        final Consumer<Response> listen = r -> {
            try {
                String m = r.request().method();
                // every write, and any call that failed: an error message can come from a check made before the save
                if (r.url().contains("/api/") && ("POST".equals(m) || "PUT".equals(m) || r.status() >= 400)) {
                    String body = "";
                    try { body = r.text().replaceAll("\\s+", " "); } catch (Exception ignore) { }
                    String sent = r.status() >= 400 ? r.request().postData() : null;
                    if (sent != null) System.out.println("PurchaseUi: the screen sent " + sent.substring(0, Math.min(3000, sent.length())));
                    http.add(r.status() + " " + m + " " + r.url().replaceFirst("^https?://[^/]+", "")
                            + " -> " + body.substring(0, Math.min(260, body.length())));
                }
            } catch (Exception ignore) { }
        };
        page.onResponse(listen);
        String toast = "";
        boolean confirmed = false;
        String problem = "";
        try {
            button.click(new Locator.ClickOptions().setTimeout(8000));
            long deadline = System.currentTimeMillis() + 90000; // Purchase Order Save can take over 25s on this server
            while (System.currentTimeMillis() < deadline) {
                page.waitForTimeout(400);
                Locator yes = confirmYes();
                if (!confirmed && yes.count() > 0) { yes.click(); confirmed = true; continue; }
                String t = popups();
                if (!t.toLowerCase().matches(ANSWER)) t = watchedToasts();
                if (t.toLowerCase().matches(ANSWER)) { toast = t; break; }
            }
        } catch (Exception e) {
            problem = "; the button could not be clicked: " + firstLine(e);
        } finally {
            page.offResponse(listen);
        }
        lastHttp = String.join(" | ", http);
        lastDiagnostics = "clicked" + (confirmed ? " and confirmed" : "") + problem + (toast.isEmpty() ? "; no message within 90s" : "")
                + (lastHttp.isEmpty() ? "" : "; server: " + lastHttp);
        System.out.println("PurchaseUi: submit -> " + lastDiagnostics + " toast=\"" + toast + "\"");
        return toast;
    }

    private static final String ANSWER = ".*(success|saved|generated|created|approved|rejected|fail|error|please|mandatory|already|cannot|invalid|select).*";

    /** A message is only shown for 3 seconds and can be gone before the next look: the page itself notes every message from now on. */
    private void watchToasts() {
        page.evaluate("() => { window.__said = []; if (window.__saidWatch) return; const css = 'app-toast-host .toast, .p-toast-message';"
                + " window.__saidWatch = new MutationObserver(list => { for (const m of list) for (const n of m.addedNodes) { if (n.nodeType !== 1) continue;"
                + " for (const t of [...(n.matches(css) ? [n] : []), ...n.querySelectorAll(css)]) window.__said.push(t.innerText || t.textContent || ''); } });"
                + " window.__saidWatch.observe(document.body, { childList: true, subtree: true }); }");
    }

    private String watchedToasts() {
        try {
            java.util.Set<String> out = new java.util.LinkedHashSet<>();
            if (page.evaluate("() => window.__said || []") instanceof List<?> said) for (Object s : said) {
                String t = clean(String.valueOf(s));
                if (!t.isEmpty() && !t.startsWith("MIMS Service Unavailable")) out.add(t);
            }
            return String.join(" | ", out);
        } catch (RuntimeException e) { return ""; }
    }

    // ---- toasts, list search answers, export buttons -------------------------------------------------------------------

    /** Clicks nothing: the toast messages on screen now. */
    public String toastNow() {
        java.util.Set<String> out = new java.util.LinkedHashSet<>();
        for (String t : page.locator("app-toast-host .toast:visible, .p-toast-message:visible").allInnerTexts()) if (!clean(t).isEmpty() && !clean(t).startsWith("MIMS Service Unavailable")) out.add(clean(t));
        return String.join(" | ", out);
    }

    /** Clicks, answers a Yes confirmation, and returns the toast(s) shown within {@code millis}. */
    public String act(Locator button, int millis) {
        Locator mims = page.locator("app-toast-host .toast:visible").filter(new Locator.FilterOptions().setHasText("MIMS Service Unavailable")).locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*close\\s*$", Pattern.CASE_INSENSITIVE)));
        if (mims.count() > 0) try { mims.first().click(new Locator.ClickOptions().setTimeout(3000)); pause(400); } catch (Exception ignore) { }
        for (int i = 0; i < 12 && !toastNow().isEmpty(); i++) pause(500);   // an older message must not be read as this one's
        final List<String> http = new java.util.concurrent.CopyOnWriteArrayList<>();
        final List<Response> writes = new java.util.concurrent.CopyOnWriteArrayList<>();
        final Consumer<Response> listen = r -> {
            String m = r.request().method();
            if (r.url().contains("/api/") && !"GET".equals(m) && !r.url().matches(".*(notifications|/mims/|partial-freeze|/fetch).*")) writes.add(r);
            if (r.url().contains("/api/") && !r.url().contains("notifications") && !r.url().contains("/mims/") && (!"GET".equals(m) || r.status() >= 400))
                http.add(r.status() + " " + m + " " + r.url().replaceFirst("^https?://[^/]+", ""));
        };
        page.onResponse(listen);
        lastConfirm = "";
        String seen = "";
        try {
            button.click(new Locator.ClickOptions().setTimeout(8000));
            for (long end = System.currentTimeMillis() + millis; System.currentTimeMillis() < end; ) {
                page.waitForTimeout(300);
                Locator yes = confirmYes();
                if (yes.count() > 0) {
                    lastConfirm = clean(page.locator("[role=alertdialog]:visible, [role=dialog]:visible").last().innerText());
                    yes.click();
                    pause(500);
                    continue;
                }
                seen = toastNow();
                if (!seen.isEmpty()) break;
            }
        } catch (Exception e) {
            seen = "";
            http.add("the button could not be clicked: " + firstLine(e));
        } finally {
            page.offResponse(listen);
        }
        lastHttp = String.join(" | ", http);
        // the screen shows only "Error" or "Failed": what the server said goes to the report
        if (seen.matches("(?i)\\s*(error|failed)\\s*") && !writes.isEmpty()) lastHttp += "; server said: " + bodyOf(writes.get(writes.size() - 1));
        System.out.println("PurchaseUi: act -> \"" + seen + "\"" + (lastConfirm.isEmpty() ? "" : " after \"" + lastConfirm + "\"") + " " + lastHttp);
        return seen;
    }

    private static String bodyOf(Response r) {
        try { String b = clean(r.text()); return b.isEmpty() ? "(empty answer)" : b.substring(0, Math.min(400, b.length())); }
        catch (Exception e) { return "(no answer to read)"; }
    }

    /** The confirmation answered during the last {@link #act}. */
    public String lastConfirm = "";
    public String searchUrl = "";
    public int searchStatus = 0;

    /** Clicks Search, waits for the list's own answer and returns the number of rows; see {@link #searchUrl}. */
    public int searchList(String api) {
        searchUrl = "";
        searchStatus = 0;
        try {
            Response answer = page.waitForResponse(r -> r.url().contains(api), new Page.WaitForResponseOptions().setTimeout(40000),
                    () -> button("Search").click());
            searchUrl = answer.url();
            searchStatus = answer.status();
        } catch (Exception e) {
            System.out.println("PurchaseUi: Search got no answer - " + firstLine(e));
        }
        pause(1500);
        return listRows().count();
    }

    /** Link or button of the screen with exactly this text or accessible name. */
    public Locator action(String text) {
        return page.locator("main button:visible, main a:visible").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^\\s*" + text + "\\s*$", Pattern.CASE_INSENSITIVE)))
                .or(page.locator("main button[aria-label='" + text + "']:visible")).first();
    }

    /** Clicks an export / copy / print button and tells what came of it: a file, a tab, the clipboard or a message; "" when nothing did. */
    public String reaction(Locator button) {
        final List<String> seen = new java.util.concurrent.CopyOnWriteArrayList<>();
        final Consumer<com.microsoft.playwright.Download> file = d -> seen.add("file " + d.suggestedFilename());
        final Consumer<Page> tab = p -> seen.add("new tab");
        page.evaluate("() => { window.__copied=''; window.__printed=false; window.print=()=>{window.__printed=true;};"
                + " try { const w=navigator.clipboard.writeText.bind(navigator.clipboard);"
                + " navigator.clipboard.writeText=t=>{window.__copied=t; return w(t);}; } catch(e) {}"
                + " document.addEventListener('copy',()=>{window.__copied=window.__copied||'(copy)';},{once:true}); }");
        page.onDownload(file);
        page.context().onPage(tab);
        try {
            button.click(new Locator.ClickOptions().setTimeout(6000));
            for (int i = 0; i < 20 && seen.isEmpty(); i++) {
                pause(400);
                String js = String.valueOf(page.evaluate("() => window.__copied ? 'copied '+window.__copied.slice(0,80) : window.__printed ? 'print dialog' : ''"));
                if (!js.isEmpty()) seen.add(clean(js));
                else if (!toastNow().isEmpty()) seen.add("message " + toastNow());
            }
        } catch (Exception e) {
            return "";
        } finally {
            page.offDownload(file);
            page.context().offPage(tab);
        }
        closeOtherTabs();
        return String.join(", ", seen);
    }

    /** Closes the report tabs, so that the next report is recognised as a new one. */
    public void closeOtherTabs() {
        for (Page p : page.context().pages()) if (p != page) try { p.close(); } catch (Exception ignore) { }
        page.bringToFront();
    }

    /** What a field or dropdown holds. */
    public String value(String css) {
        Locator box = page.locator(css).first();
        try { return clean(box.inputValue(new Locator.InputValueOptions().setTimeout(1500))); }
        catch (Exception e) { try { return clean(box.innerText(new Locator.InnerTextOptions().setTimeout(1500))); } catch (Exception x) { return ""; } }
    }

    /** Types an item name like a user and picks the suggestion holding {@code wanted} (else the first); returns the suggestion. */
    public String pickSuggestion(String css, String text, String wanted) {
        Locator box = page.locator(css).first();
        box.click();
        box.press("Control+a");
        box.pressSequentially(text, new Locator.PressSequentiallyOptions().setDelay(90));
        try { options().first().waitFor(new Locator.WaitForOptions().setTimeout(20000)); } catch (Exception e) { return ""; }
        pause(2000);   // the list is sent again while typing
        Locator hit = options().filter(new Locator.FilterOptions().setHasText(wanted));
        Locator pick = hit.count() > 0 ? hit.first() : options().first();
        String chosen = clean(pick.innerText());
        pick.click();
        pause(2500);
        return chosen;
    }
    // ---- patient box shared by the Point Of Sale screens ---------------------------------------------------------------

    /** The button beside the MRN box named {@code name} by its title or its aria-label. */
    private Locator iconButton(String name) {
        return page.locator("main button[title='" + name + "' i]:visible, main button[aria-label='" + name + "' i]:visible").first();
    }

    /** Enters the MRN and clicks Find Patient; returns the message shown, "" when there was none (the patient was found). */
    public String findPatient(String box, String mrn) {
        page.locator(box).fill(mrn);
        return act(iconButton("Find patient"), 7000);
    }

    /** Search Patient popup: types a name, clicks Search, counts the patients listed and closes it; -1 when it did not open. */
    public int patientPopup(String name) {
        try {
            iconButton("Search patient").click(new Locator.ClickOptions().setTimeout(6000));
            Locator popup = dialog("#ps-uuid");
            popup.waitFor(new Locator.WaitForOptions().setTimeout(15000));
            popup.locator("#ps-name").fill(name);
            popup.locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Search\\s*$"))).last().click();
            Locator hits = popup.locator("tbody tr").filter(new Locator.FilterOptions().setHasText(Pattern.compile(Pattern.quote(name).replace("\\Q", "").replace("\\E", ""), Pattern.CASE_INSENSITIVE)));
            for (int i = 0; i < 40 && hits.count() == 0; i++) pause(700);
            int found = hits.count();
            popup.locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Close\\s*$"))).last().click();
            pause(900);
            return found;
        } catch (Exception e) {
            System.out.println("PurchaseUi: patient popup - " + firstLine(e));
            page.keyboard().press("Escape");
            pause(600);
            return -1;
        }
    }

    /** Clicks the radio / checkbox with this caption inside the group (a fieldset or radiogroup) named {@code group}; "" group = anywhere. */
    public boolean option(String group, String caption) {
        String scope = group.isEmpty() ? "main" : "main fieldset:has(legend:text-is('" + group + "')), main [aria-label='" + group + "']";
        Locator label = page.locator(scope).first().locator("label, button").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^\\s*" + caption + "\\s*$", Pattern.CASE_INSENSITIVE))).first();
        try { label.click(new Locator.ClickOptions().setTimeout(6000)); pause(700); return true; }
        catch (Exception e) { System.out.println("PurchaseUi: option " + group + " / " + caption + " - " + firstLine(e)); return false; }
    }
}
