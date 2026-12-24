package com.kpj.tests.Ip;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/**
 * Common ground of the IP screens on the redesigned nHIS UI (/ipd/...). Opens a screen through the side menu,
 * and offers helpers for the ag-grid lists, the filter bar and the popups.
 */
public abstract class IpUiBase extends DevHisBase {

    protected NewUi ui;
    private final String title, route;
    private final String[] groups;

    /** @param groups side-menu groups to expand before the screen's link, e.g. "Bed Management" (IP is always opened). */
    protected IpUiBase(String id, String title, String route, String... groups) {
        super(id);
        this.title = title; this.route = route; this.groups = groups;
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    /** The screen's own steps; the screen is already open when this runs. */
    protected abstract void screen();

    protected String description() { return area() + " > " + title; }

    /** The top side-menu group of the screen ("IP" here; other modules override it). */
    protected String area() { return "IP"; }

    @Override
    protected void body() {
        meta(area() + " - " + title, area() + " > " + (groups.length > 0 ? String.join(" > ", groups) + " > " : "") + title, description());
        ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");
        boolean ok = openScreen();
        step(page, "Open " + title, "Side menu: " + area() + " > " + (groups.length > 0 ? String.join(" > ", groups) + " > " : "") + title,
                "The " + title + " screen is shown", ok ? "Opened " + page.url().replaceFirst("https?://[^/]+", "") + " - " + heading() : "Did NOT open (now on " + page.url() + ")",
                ok ? "PASS" : "FAIL");
        if (!ok) return;
        quiet();
        try {
            screen();
        } catch (RuntimeException e) {
            for (StackTraceElement f : e.getStackTrace()) if (f.getClassName().startsWith("com.kpj.tests.Ip")) { System.out.println("SCREEN-ERR at " + f.getClassName().replace("com.kpj.tests.Ip.", "") + ":" + f.getLineNumber() + " " + f.getMethodName()); break; }
            throw e;
        }
        addSummary("Application URL", BASE + route);
    }

    protected String heading() {
        Locator h = page.locator("main h1, main h2, h1:visible").first();
        return h.count() == 0 ? "" : h.innerText().trim().replaceAll("\\s+", " ");
    }

    /** Turns the CSS animations off so screenshots and clicks do not wait for them. */
    protected void quiet() {
        page.addStyleTag(new Page.AddStyleTagOptions().setContent("*,*::before,*::after{animation:none!important;transition:none!important}"));
    }

    protected boolean openScreen() {
        Locator link = page.locator("a[href='" + route + "']");
        for (int i = 0; i < 3 && !link.first().isVisible(); i++) {
            expand(area());
            for (String g : groups) expand(g);
        }
        try {
            link.first().click();
            page.waitForURL(u -> u.endsWith(route), new Page.WaitForURLOptions().setTimeout(15000));
        } catch (Exception e) {
            System.out.println("MENU-ERR " + route + ": " + String.valueOf(e.getMessage()).split("\\R")[0]);
            ui.go(route);
        }
        page.waitForTimeout(3500);
        return page.url().endsWith(route);
    }

    private void expand(String group) {
        Locator g = page.locator("aside button:text-is('" + group + "'), nav button:text-is('" + group + "'), aside button:has-text('" + group + "')").first();
        try {
            if (g.count() > 0 && !"true".equals(g.getAttribute("aria-expanded"))) { g.click(); page.waitForTimeout(700); }
        } catch (Exception ignore) { }
    }

    /** Menu hop to another IP screen. */
    protected boolean goTo(String route2, String... groups2) {
        Locator link = page.locator("a[href='" + route2 + "']");
        for (int i = 0; i < 3 && !link.first().isVisible(); i++) { expand(area()); for (String g : groups2) expand(g); }
        try { link.first().click(); page.waitForURL(u -> u.endsWith(route2), new Page.WaitForURLOptions().setTimeout(15000)); }
        catch (Exception e) { ui.go(route2); }
        page.waitForTimeout(3500);
        return page.url().endsWith(route2);
    }

    // ---- helpers -------------------------------------------------------------------------------------------

    protected Locator btn(String text) { return page.locator("main button:text-is('" + text + "')").first(); }

    protected boolean has(String text) { return page.locator("main button:text-is('" + text + "'):visible").count() > 0; }

    protected Locator dialog() { return page.locator("[role=dialog]:visible:not(.p-datepicker-panel), [role=alertdialog]:visible").last(); }

    protected String dialogText() {
        Locator d = dialog();
        return d.count() == 0 ? "" : d.innerText().replaceAll("\\s+", " ").trim();
    }

    /** Closes whatever popup is open (Close / Cancel / x / Escape). */
    protected void closeDialog() {
        for (int i = 0; i < 4 && dialog().count() > 0; i++) {
            Locator d = dialog();
            Locator b = d.locator("button:text-is('Close'), button:text-is('Cancel'), button:text-is('No'), button[aria-label='Close'], button.p-dialog-close-button").first();
            try { if (b.count() > 0) b.click(); else page.keyboard().press("Escape"); } catch (Exception e) { page.keyboard().press("Escape"); }
            page.waitForTimeout(700);
        }
    }

    /** Debug aid: -Dip.debug prints the grid's first row markup. */
    protected void dumpGrid(String tag) {
        if (System.getProperty("ip.debug") == null) return;
        System.out.println("GRID " + tag + ": " + page.evaluate("() => { const r=[...document.querySelectorAll('.ag-row')]; return r.length+' rows; first: '+(r[0]?r[0].outerHTML.replace(/_ngcontent-[^ ]*/g,'').slice(0,1200):'-')+' | roots: '+[...document.querySelectorAll('[class*=ag-root]')].map(e=>e.className.slice(0,60)).join(';'); }"));
    }

    /** Debug aid: -Dip.debug prints the visible form controls (id, label, type, options). */
    protected void dumpForm(String tag) {
        if (System.getProperty("ip.debug") == null) return;
        System.out.println("FORM " + tag + " url=" + page.url() + " :: " + page.evaluate("() => { const v=e=>e.getClientRects().length; return [...document.querySelectorAll('main input,main select,main textarea,main button,[role=dialog] input,[role=dialog] select,[role=dialog] textarea,[role=dialog] button')].filter(v).map(e=>{const l=e.id&&document.querySelector('label[for=\"'+e.id+'\"]'); return e.tagName[0]+':'+(e.id||e.getAttribute('aria-label')||e.getAttribute('placeholder')||'')+(l?'('+l.textContent.trim().slice(0,22)+')':'')+(e.tagName==='SELECT'?'['+e.options.length+']':e.tagName==='BUTTON'?'='+e.textContent.trim().replace(/\\s+/g,' ').slice(0,24):'')+(e.disabled?'!dis':'')}).join(', ')}"));
    }

    protected Locator gridRows() { return page.locator(".ag-row"); }

    protected int rowCount() { return gridRows().count(); }

    /** The text of the grid's "N to M of T" footer, or "". */
    protected String gridFooter() {
        Locator f = page.locator(".ag-paging-panel").first();
        return f.count() == 0 ? "" : f.innerText().replaceAll("\\s+", " ").trim();
    }

    protected String headers() {
        return String.join(" | ", page.locator(".ag-header-cell-text:visible, main th:visible").allInnerTexts()).replaceAll("\\s+", " ").trim();
    }

    protected void search() {
        btn("Search").click();
        page.waitForTimeout(4000);
    }

    protected void setDate(String id, String ddMMyyyy) {
        Locator f = page.locator("#" + id);
        f.click();
        f.press("Control+a");
        f.pressSequentially(ddMMyyyy);
        f.press("Tab");
        page.keyboard().press("Escape");
        page.waitForTimeout(500);
    }

    /** One line of what the screen is showing now (toasts and popups). */
    protected String said() {
        String t = String.join(" | ", page.locator(".p-toast:visible, [class*=toast]:visible").allInnerTexts()).replaceAll("\\s+", " ").trim();
        return t.isEmpty() ? ui.popups() : t;
    }

    protected void pass(String name, String did, String expected, String actual) { step(page, name, did, expected, actual, "PASS"); }

    protected void check(String name, String did, String expected, String actual, boolean ok) { step(page, name, did, expected, actual, ok ? "PASS" : "FAIL"); }


    /**
     * Clicks a button and records what it did: a popup, a new tab, another screen or a message. The effect is undone
     * (popup closed, new tab closed, back to this screen) so the next check starts clean. Returns true if it did something.
     */
    protected boolean probe(String name, Locator button, String expected) {
        String route0 = page.url().replaceFirst("https?://[^/]+", "");
        int tabs0 = page.context().pages().size();
        if (button.count() == 0) { check(name, "Click " + name, expected, "The button is not on the screen", false); return false; }
        if (!button.isEnabled()) { check(name, "Click " + name, expected, "The button is disabled", false); return false; }
        button.click();
        page.waitForTimeout(3500);
        // a slow popup / report: give it one more chance before calling it "nothing happened"
        if (dialogText().isEmpty() && said().isEmpty() && page.context().pages().size() == tabs0 && page.url().replaceFirst("https?://[^/]+", "").equals(route0)) page.waitForTimeout(4500);
        String d = dialogText(), toast = said(), now = page.url().replaceFirst("https?://[^/]+", "");
        java.util.List<Page> pages = page.context().pages();
        Page fresh = pages.size() > tabs0 ? pages.get(pages.size() - 1) : null;
        String what = fresh != null ? "Opened a new tab: " + fresh.url()
                : !now.equals(route0) ? "Opened screen " + now + " - " + heading()
                : !d.isEmpty() ? "Popup: " + d.substring(0, Math.min(300, d.length()))
                : !toast.isEmpty() ? "Message: " + toast.substring(0, Math.min(300, toast.length())) : "";
        boolean bad = what.toLowerCase().matches("(?s).*(error|failed|not configured|not found).*");
        check(name, "Click " + name, expected, what.isEmpty() ? "Nothing happened: no popup, tab, screen or message" : what, !what.isEmpty() && !bad);
        if (fresh != null) { try { fresh.close(); } catch (Exception ignore) { } page.bringToFront(); }
        closeDialog();
        if (!page.url().replaceFirst("https?://[^/]+", "").equals(route0)) { ui.go(route0); quiet(); }
        return !what.isEmpty();
    }

    /** Clicks the first row's cell so row actions become enabled; returns the row's text. */
    protected String selectFirstRow() {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                Locator r = gridRows().first();
                if (r.count() == 0) { page.waitForTimeout(2500); continue; }
                String text = r.innerText().replaceAll("\\s+", " ").trim();
                Locator cells = r.locator(".ag-cell");
                // the first cell is the pinned Actions menu button on the new screens: click a plain data cell instead
                int from = cells.count() > 2 ? 2 : 1;
                for (int i = from; i < Math.min(cells.count(), from + 3); i++) {
                    cells.nth(i).click(new Locator.ClickOptions().setTimeout(6000));
                    page.waitForTimeout(800);
                    if (page.locator(".ag-row-selected").count() > 0) return text;
                }
            } catch (RuntimeException e) {
                page.waitForTimeout(2000);
            }
        }
        return gridRows().count() == 0 ? "" : gridRows().first().innerText().replaceAll("\\s+", " ").trim();
    }

    /** Waits up to 20 s for the grid to show at least one row (these lists reload on their own); returns the row count. */
    protected int waitRows() {
        for (int i = 0; i < 10 && rowCount() == 0; i++) page.waitForTimeout(2000);
        return rowCount();
    }

    /** Clicks a tab-like toggle button (e.g. "Expected Discharge List"). */
    protected void tab(String name) {
        btn(name).click();
        page.waitForTimeout(1200);
    }


    /** Waits (up to 15 s) until a native select has real options. */
    protected void waitOptions(String id) {
        try {
            page.waitForFunction("id => { const s=document.getElementById(id); return s && s.options.length > 1; }", id, new Page.WaitForFunctionOptions().setTimeout(15000));
        } catch (Exception ignore) { }
    }

    /** Native <select>: keeps the current choice if there is one, else picks the first real option. Returns the chosen text ("" if none). */
    protected String pick(String id) {
        Locator s = page.locator("#" + id);
        if (s.count() == 0 || !s.isEnabled()) return "";
        waitOptions(id);
        for (int attempt = 0; attempt < 5; attempt++) {
            Object cur = s.evaluate("e => e.selectedIndex > 0 && !/^\\s*-*\\s*select/i.test(e.options[e.selectedIndex].text) ? e.options[e.selectedIndex].text : ''");
            if (!String.valueOf(cur).isEmpty()) return String.valueOf(cur).trim();
            int i = ((Number) s.evaluate("e => [...e.options].findIndex((o,i) => i>0 && !/^\\s*-*\\s*select/i.test(o.text))")).intValue();
            if (i > 0) { s.selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(i)); page.waitForTimeout(1200); }
            else page.waitForTimeout(1000);
        }
        return "";
    }

    protected String chosen(String id) {
        Locator s = page.locator("#" + id);
        return s.count() == 0 ? "" : String.valueOf(s.evaluate("e => e.tagName==='SELECT' ? (e.selectedIndex>=0 ? e.options[e.selectedIndex].text : '') : e.value")).trim();
    }

    /** Native <select>: chooses the option with exactly this text (a trailing "(code)" ignored), else the first that contains it (case-insensitive). */
    protected boolean pickText(String id, String text) {
        Locator s = page.locator("#" + id);
        waitOptions(id);
        int i = ((Number) s.evaluate("(e,t) => { const l=t.toLowerCase(); const a=[...e.options]; const x=a.findIndex(o => o.text.trim().toLowerCase().replace(/\\s*\\([^)]*\\)$/,'')===l); return x>=0 ? x : a.findIndex(o => o.text.toLowerCase().includes(l)); }", text)).intValue();
        if (i < 0) return false;
        s.selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(i));
        page.waitForTimeout(1200);
        return true;
    }

    protected void fill(String id, String value) {
        Locator f = page.locator("#" + id);
        try {
            f.scrollIntoViewIfNeeded(new Locator.ScrollIntoViewIfNeededOptions().setTimeout(8000));
            f.click(new Locator.ClickOptions().setTimeout(8000));
            f.press("Control+a");
            f.pressSequentially(value);
            f.press("Tab");
        } catch (RuntimeException e) {
            throw new IllegalStateException("Could not type into #" + id + " (" + (f.count() == 0 ? "not on the screen" : f.isVisible() ? "covered or disabled" : "hidden") + ")", e);
        }
        page.waitForTimeout(400);
    }

    /** The "N required fields missing" chip text, or "". */
    protected String missing() {
        Locator chip = page.locator("button:has-text('required field')").filter(new Locator.FilterOptions().setHasText("missing"));
        return chip.count() == 0 || !chip.first().isVisible() ? "" : chip.first().innerText().replaceAll("\\s+", " ").trim();
    }

    /** Runs one section; a failure becomes a FAIL step instead of ending the whole run. */
    protected void section(String name, Runnable r) {
        String only = System.getProperty("ip.only", "").toLowerCase();
        if (!only.isEmpty() && !java.util.List.of(only.split(",")).contains(name.toLowerCase())) return;
        try {
            r.run();
        } catch (Exception e) {
            String m = String.valueOf(e.getMessage()).replaceAll("\\s+", " ");
            m = m.contains("Call log") ? "Timed out. " + m.substring(m.indexOf("Call log")) : m;
            m = m.substring(0, Math.min(400, m.length()));
            System.out.println("SECTION-ERR " + name + ": " + m);
            String full = String.valueOf(e.getMessage()); int hit = full.indexOf("intercepts");
            if (hit >= 0) System.out.println("SECTION-ERR blocker: " + full.substring(Math.max(0, hit - 250), hit + 40).replaceAll("\\s+", " "));
            step(page, name + " - error", "Run the " + name + " section", "No error", m + " | " + ui.popups(), "FAIL");
            try { closeDialog(); } catch (Exception ignore) { }
        }
    }

    /**
     * Picks a patient the way a person does when the MRN box refuses an MRN: the search icon beside it opens "Patient Search";
     * type a few digits, Search, click a row's Select. {@code status} is an optional status button ("Deceased", "Discharged"...),
     * {@code nameRegex} an optional preference for the patient's name (a test-looking one first). Returns the MRN, or "" when nothing was picked.
     */
    /** MRNs the lookup helper must pass over (patients a screen already refused). */
    protected final java.util.Set<String> lookupSkip = new java.util.HashSet<>();

    protected String pickPatientViaLookup(String status, String nameRegex, String... mrnFragments) {
        return pickPatientViaLookupAt(null, status, nameRegex, mrnFragments);
    }

    /** Same, for screens whose lookup icon has no label: it is the 2nd button after the MRN box {@code mrnBoxId}. */
    protected String pickPatientViaLookupAt(String mrnBoxId, String status, String nameRegex, String... mrnFragments) {
        for (String frag : mrnFragments) {
            Locator open = mrnBoxId != null ? page.locator("#" + mrnBoxId).locator("xpath=following::button[2]")
                    : page.locator("button[aria-label='Search patient']:visible").first();
            if (open.count() == 0) return "";
            open.click();
            page.waitForTimeout(2000);
            Locator d = page.locator("[role=dialog]:visible").last();
            if (status != null && !status.isEmpty()) {
                Locator sb = d.locator("button:text-is('" + status + "')");
                if (sb.count() > 0 && !sb.first().isEnabled()) {
                    // the status chips only work for inpatients
                    Locator ipd = d.locator("button:text-is('IPD')");
                    if (ipd.count() > 0 && ipd.first().isEnabled()) { ipd.first().click(); page.waitForTimeout(600); }
                }
                if (sb.count() > 0 && sb.first().isEnabled()) sb.first().click();
            }
            if (!frag.isEmpty()) {
                Locator m = d.locator("#ps-mrn");
                m.click();
                m.press("Control+a");
                m.pressSequentially(frag);
            }
            d.locator("button[type=submit]").first().click();
            page.waitForTimeout(5000);
            Locator rows = d.locator("tr:has(button[aria-label^='Select '])");
            int n = rows.count();
            if (n == 0) { System.out.println("LOOKUP " + status + "/" + frag + ": no rows"); closeDialog(); continue; }
            Locator pickRow = null;
            // rows already used and refused (lookupSkip) are passed over; a name match is preferred
            for (int pass = 0; pass < 2 && pickRow == null; pass++) {
                for (int i = 0; i < n && pickRow == null; i++) {
                    String mr = String.valueOf(rows.nth(i).locator("button[aria-label^='Select ']").first().getAttribute("aria-label")).replace("Select ", "").trim();
                    if (lookupSkip.contains(mr)) continue;
                    if (pass == 0 && nameRegex != null && !java.util.regex.Pattern.compile(nameRegex, java.util.regex.Pattern.CASE_INSENSITIVE).matcher(rows.nth(i).innerText()).find()) continue;
                    pickRow = rows.nth(i);
                }
            }
            if (pickRow == null) { System.out.println("LOOKUP " + frag + ": every row already tried"); closeDialog(); continue; }
            Locator b = pickRow.locator("button[aria-label^='Select ']").first();
            String mrn = String.valueOf(b.getAttribute("aria-label")).replace("Select ", "").trim();
            String name = pickRow.innerText().replaceAll("\\s+", " ");
            b.click();
            page.waitForTimeout(3500);
            System.out.println("LOOKUP picked " + mrn + " | " + name.substring(0, Math.min(90, name.length())));
            return mrn;
        }
        return "";
    }
}
