package com.kpj.pages.AncillaryServices_page.BiomedicalWaste_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Request;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.SelectOption;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ancillary Services &gt; Bio Medical Waste &gt; <b>Waste Bag Transaction</b> - Page Object for the redesigned nHIS UI
 * ({@code /ancillary/waste-bag}; the Add form is {@code .../new}). Replaces the old AngularJS version (kept as {@code .legacy-ui}).
 *
 * <p>Checked live on 22 Dec 2026. <b>List:</b> heading "Waste Bag Transaction", description "Bio medical waste bags collected by type, count
 * and weight", Add, From Date {@code #wbFrom}, To Date {@code #wbTo} (both empty at first), Search, tiles <i>Transactions / Total Bags / Total Weight</i>,
 * Copy / CSV / Excel / PDF / Print, a list search box ("Search the list") and a grid with Transaction Date, Bag Type, Quantity, Weight, Edit
 * ("No Records Found!" when empty). Reads {@code GET /api/ancillary/linen/waste-bag/list} and {@code .../bag-types}.
 * <b>Form</b> "Add / Update Bag Details": Date {@code #BMWDate} (today), Bag Type {@code #BMWbagTyp}, Quantity {@code #BMWqty} and Weight
 * {@code #BMWwt} (both max 6 characters), Save and Back.</p>
 *
 * <p>Write safety: {@link #blockWrites()} aborts every non-GET call to the waste-bag API, so validation clicks on Save cannot create a record;
 * only {@link #saveForReal()} lets a save through. The session lives in memory: reach the screen through the side menu only.</p>
 */
public class WasteBagTransaction extends BasePage {

    public WasteBagTransaction(Page page) { super(page); }

    public static final String ROUTE = "/ancillary/waste-bag";
    public static final String HEADING = "Waste Bag Transaction";
    public static final List<String> EXPECTED_COLUMNS = List.of("Transaction Date", "Bag Type", "Quantity", "Weight", "Edit");
    private static final String API = "/api/ancillary/linen/waste-bag";

    /** What a Save click did while writes were blocked. */
    public static final class BlockedSave {
        public final boolean writeAttempted;
        public final String message;
        public final boolean stayedOnForm;
        BlockedSave(boolean a, String m, boolean s) { writeAttempted = a; message = m; stayedOnForm = s; }
    }

    private final List<String> listCalls = new CopyOnWriteArrayList<>();
    private final List<String> writeCalls = new CopyOnWriteArrayList<>();
    private final List<String> blockedCalls = new CopyOnWriteArrayList<>();
    private volatile boolean blocking = false;

    private Locator main() { return page.locator("main").first(); }
    private static boolean visible(Locator l) { try { return l.first().isVisible(); } catch (Exception e) { return false; } }
    private static String firstLine(Exception e) { return String.valueOf(e.getMessage()).split("\\n")[0]; }

    // ---- evidence -------------------------------------------------------------------

    public void watch() {
        page.onResponse((Response r) -> {
            Request q = r.request();
            String url = r.url();
            if (!url.toLowerCase(Locale.ROOT).contains("/api/")) return;
            String line = q.method() + " " + r.status() + " " + url.replaceAll("^https?://[^/]+", "");
            if ("GET".equalsIgnoreCase(q.method())) { if (url.contains(API + "/list")) listCalls.add(line); }
            else if (!"OPTIONS".equalsIgnoreCase(q.method()) && !line.contains("/notifications/")) writeCalls.add(line);
        });
    }

    /** Abort every non-GET call to the waste-bag API so nothing can be saved. */
    public void blockWrites() {
        if (blocking) return;
        blocking = true;
        page.route("**" + API + "**", route -> {
            if ("GET".equalsIgnoreCase(route.request().method())) route.resume();
            else { blockedCalls.add(route.request().method() + " " + route.request().url().replaceAll("^https?://[^/]+", "")); route.abort(); }
        });
    }

    public void allowWrites() {
        if (!blocking) return;
        blocking = false;
        try { page.unroute("**" + API + "**"); } catch (Exception ignore) { }
    }

    public int mark() { return writeCalls.size() * 10000 + listCalls.size(); }
    public String writesSince(int m) { return slice(writeCalls, m / 10000); }
    public String listCallsSince(int m) { return slice(listCalls, m % 10000); }
    public int blockedCount() { return blockedCalls.size(); }

    private static String slice(List<String> l, int from) {
        List<String> s = new ArrayList<>(l.subList(Math.min(from, l.size()), l.size()));
        return s.isEmpty() ? "none" : String.join("; ", s.subList(0, Math.min(4, s.size())));
    }

    // ---- navigation -------------------------------------------------------------------

    /** Side menu: Toggle menu -&gt; search "Waste" -&gt; Bio Medical Waste -&gt; Waste Bag Transaction. */
    public boolean navigateViaMenu() {
        for (int attempt = 0; attempt < 3 && !onListScreen(); attempt++) {
            Locator link = page.locator("a[href='" + ROUTE + "']");
            if (!visible(link)) {
                Locator search = page.getByPlaceholder("Search menu");
                if (!visible(search)) {
                    try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")).first().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception ignore) { }
                    waitForAngular(600);
                }
                try { search.first().fill("Waste Bag", new Locator.FillOptions().setTimeout(6000)); } catch (Exception ignore) { }
                waitForAngular(600);
                if (!visible(link)) {
                    try { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(Pattern.compile("Bio Medical Waste", Pattern.CASE_INSENSITIVE))).first().click(new Locator.ClickOptions().setTimeout(4000)); } catch (Exception ignore) { }
                    waitForAngular(500);
                }
            }
            try { link.first().click(new Locator.ClickOptions().setTimeout(6000)); }
            catch (Exception e) { System.out.println("WasteBagTransaction.navigateViaMenu: " + firstLine(e)); }
            waitForListScreen(20000);
        }
        return onListScreen();
    }

    public boolean waitForListScreen(int timeoutMs) {
        try {
            page.waitForURL(Pattern.compile(".*" + Pattern.quote(ROUTE) + "/?$"), new Page.WaitForURLOptions().setTimeout(timeoutMs));
            page.locator("#wbFrom").waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs));
            waitForAngular(600);
            return true;
        } catch (Exception e) { return false; }
    }

    public boolean onListScreen() { return page.url().replaceAll("[?#].*$", "").replaceAll("/+$", "").endsWith(ROUTE) && visible(page.locator("#wbFrom")); }
    public boolean onForm() { return page.url().replaceAll("[?#].*$", "").endsWith(ROUTE + "/new") && visible(page.locator("#BMWqty")); }
    public String currentScreen() { return page.url().replaceAll("^https?://[^/]+", ""); }

    // ---- list ----------------------------------------------------------------------------

    public String heading() {
        try { return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(HEADING).setExact(true)).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    public String description() {
        try { return main().getByText(Pattern.compile("^\\s*Bio medical waste bags collected.*")).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    public Locator searchButton() { return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Search").setExact(true)).first(); }
    public Locator addButton() { return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Add").setExact(true)).first(); }
    public boolean buttonShown(String name) { return visible(main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true))); }
    public boolean listSearchBoxShown() { return visible(main().getByLabel("Search the list")); }
    public String fromDate() { try { return page.locator("#wbFrom").inputValue(); } catch (Exception e) { return ""; } }
    public String toDate() { try { return page.locator("#wbTo").inputValue(); } catch (Exception e) { return ""; } }

    public void setDates(String from, String to) {
        try {
            page.locator("#wbFrom").fill(from == null ? "" : from);
            page.locator("#wbTo").fill(to == null ? "" : to);
            page.keyboard().press("Escape");
            page.waitForTimeout(300);
        } catch (Exception e) { System.out.println("WasteBagTransaction.setDates: " + firstLine(e)); }
    }

    /** Click Search; returns the list call it caused (method, status, url) or "" if none within 10 s. */
    public String search() {
        int before = listCalls.size();
        try { searchButton().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception e) { return ""; }
        for (int i = 0; i < 40 && listCalls.size() == before; i++) page.waitForTimeout(250);
        page.waitForTimeout(700);
        return listCalls.size() > before ? listCalls.get(listCalls.size() - 1) : "";
    }

    /** Tiles: Transactions / Total Bags / Total Weight as text; "" when missing. */
    public String tile(String label) {
        try {
            Matcher m = Pattern.compile(Pattern.quote(label) + "\\s*\\n\\s*([\\d.,]+)").matcher(main().innerText());
            return m.find() ? m.group(1) : "";
        } catch (Exception e) { return ""; }
    }

    public List<String> gridColumns() {
        List<String> out = new ArrayList<>();
        try { for (String t : main().locator("[role=columnheader]").allInnerTexts()) if (!t.isBlank()) out.add(t.trim()); } catch (Exception ignore) { }
        return out;
    }

    /** Visible rows as lists of cell texts. */
    @SuppressWarnings("unchecked")
    public List<List<String>> rows() {
        List<List<String>> out = new ArrayList<>();
        try {
            Object r = page.evaluate("() => [...document.querySelectorAll('main .ag-center-cols-container [role=row], main [role=rowgroup] [role=row]')]"
                    + ".filter(r=>r.querySelector('[role=gridcell]')).map(r=>[...r.querySelectorAll('[role=gridcell]')].map(c=>c.innerText.trim()))");
            if (r instanceof List) for (Object row : (List<Object>) r) { List<String> cells = new ArrayList<>(); for (Object c : (List<Object>) row) cells.add(String.valueOf(c)); out.add(cells); }
        } catch (Exception e) { System.out.println("WasteBagTransaction.rows: " + firstLine(e)); }
        return out;
    }

    public boolean emptyMessageShown() { return visible(main().getByText("No Records Found!")); }
    public String paginationText() {
        try { Matcher m = Pattern.compile("\\d+ to \\d+ of \\d+").matcher(main().innerText()); return m.find() ? m.group() : ""; } catch (Exception e) { return ""; }
    }

    /** Bag types the server offers, as read with a GET; empty if none or the call fails. */
    @SuppressWarnings("unchecked")
    public List<String> apiBagTypes() {
        List<String> out = new ArrayList<>();
        try {
            Object r = page.evaluate("async () => { const r=await fetch('" + API + "/bag-types',{credentials:'include'}); if(!r.ok) return ['__HTTP_'+r.status]; const j=await r.json();"
                    + " return j.map(x=>typeof x==='string'? x : (x.text||x.name||x.bagType||x.bagtype||JSON.stringify(x))); }");
            if (r instanceof List) for (Object o : (List<Object>) r) out.add(String.valueOf(o));
        } catch (Exception e) { System.out.println("WasteBagTransaction.apiBagTypes: " + firstLine(e)); }
        return out;
    }

    // ---- form -----------------------------------------------------------------------------------

    public boolean openAddForm() {
        try {
            addButton().click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForURL(Pattern.compile(".*/new/?$"), new Page.WaitForURLOptions().setTimeout(15000));
            page.locator("#BMWqty").waitFor(new Locator.WaitForOptions().setTimeout(10000));
            waitForAngular(600);
        } catch (Exception e) { System.out.println("WasteBagTransaction.openAddForm: " + firstLine(e)); }
        return onForm();
    }

    public String formHeading() {
        try { return main().getByText(Pattern.compile("Add / Update Bag Details")).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    public Locator saveButton() { return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Save").setExact(true)).first(); }
    public Locator backButton() { return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Back").setExact(true)).first(); }

    public String formDate() { try { return page.locator("#BMWDate").inputValue(); } catch (Exception e) { return ""; } }
    public String quantity() { try { return page.locator("#BMWqty").inputValue(); } catch (Exception e) { return ""; } }
    public String weight() { try { return page.locator("#BMWwt").inputValue(); } catch (Exception e) { return ""; } }
    public int quantityMax() { return maxLength("#BMWqty"); }
    public int weightMax() { return maxLength("#BMWwt"); }

    private int maxLength(String sel) {
        try { String v = page.locator(sel).getAttribute("maxlength"); return v == null ? -1 : Integer.parseInt(v); } catch (Exception e) { return -1; }
    }

    /** Real options of the Bag Type dropdown (the "Select" prompt is left out). */
    public List<String> bagTypeOptions() {
        List<String> out = new ArrayList<>();
        try { for (String t : page.locator("#BMWbagTyp option").allInnerTexts()) { String x = t.trim(); if (!x.isEmpty() && !x.equalsIgnoreCase("Select")) out.add(x); } } catch (Exception ignore) { }
        return out;
    }

    public String selectedBagType() {
        try { return String.valueOf(page.evaluate("() => { const s=document.getElementById('BMWbagTyp'); return s && s.selectedIndex>=0 ? s.options[s.selectedIndex].text.trim() : ''; }")); } catch (Exception e) { return ""; }
    }

    public boolean selectBagType(String text) {
        try { page.locator("#BMWbagTyp").selectOption(new SelectOption().setLabel(text), new Locator.SelectOptionOptions().setTimeout(6000)); waitForAngular(300); return selectedBagType().equals(text); }
        catch (Exception e) { return false; }
    }

    public String typeQuantity(String text) { return typeInto("#BMWqty", text); }
    public String typeWeight(String text) { return typeInto("#BMWwt", text); }

    private String typeInto(String sel, String text) {
        try {
            Locator l = page.locator(sel);
            l.fill("");
            l.pressSequentially(text, new Locator.PressSequentiallyOptions().setDelay(15));
            return l.inputValue();
        } catch (Exception e) { return "(error: " + firstLine(e) + ")"; }
    }

    public void clearForm() {
        try { page.locator("#BMWqty").fill(""); page.locator("#BMWwt").fill(""); } catch (Exception ignore) { }
    }

    /** First toast/alert text within the time, "" if none. */
    public String toast(int ms) {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) {
            try {
                Object r = page.evaluate("() => { const t=[...document.querySelectorAll('[role=alert],[role=status],.toast,.p-toast')].map(x=>x.innerText.trim()).filter(x=>x); return t.length? t.join(' | ') : ''; }");
                if (r != null && !r.toString().isEmpty()) return r.toString();
            } catch (Exception ignore) { }
            page.waitForTimeout(250);
        }
        return "";
    }

    /** Messages shown inside the form (inline validation), joined; "" if none. */
    public String inlineMessages() {
        try {
            Object r = page.evaluate("() => [...document.querySelectorAll('main [role=alert], main .error, main [class*=invalid], main [class*=error], main .text-danger')].map(x=>x.innerText.trim()).filter(x=>x).join(' | ')");
            return r == null ? "" : r.toString();
        } catch (Exception e) { return ""; }
    }

    /** Click Save with every write aborted; reports whether the app tried to write and what message it showed. */
    public BlockedSave saveWithSaveBlocked() {
        blockWrites();
        int before = blockedCalls.size();
        try { saveButton().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception e) { return new BlockedSave(false, "(Save not clickable: " + firstLine(e) + ")", onForm()); }
        page.waitForTimeout(1200);
        String msg = toast(2500);
        String inline = inlineMessages();
        return new BlockedSave(blockedCalls.size() > before, (msg + (inline.isEmpty() ? "" : (msg.isEmpty() ? "" : " | ") + inline)).trim(), onForm());
    }

    /** Click Save and let it through. &#9888; creates a real record. Returns the toast text. */
    public String saveForReal() {
        allowWrites();
        try { saveButton().click(new Locator.ClickOptions().setTimeout(6000)); } catch (Exception e) { return "(Save not clickable: " + firstLine(e) + ")"; }
        return toast(8000);
    }

    public boolean back() {
        try {
            backButton().click(new Locator.ClickOptions().setTimeout(6000));
            page.waitForURL(Pattern.compile(".*" + Pattern.quote(ROUTE) + "/?$"), new Page.WaitForURLOptions().setTimeout(10000));
        } catch (Exception e) { System.out.println("WasteBagTransaction.back: " + firstLine(e)); }
        return onListScreen();
    }

    public void scrollToBottom() { try { page.evaluate("() => { const m=document.querySelector('main'); [m, document.scrollingElement].forEach(e=>{ if(e) e.scrollTop=e.scrollHeight; }); }"); page.waitForTimeout(400); } catch (Exception ignore) { } }
    public void scrollToTop() { try { page.evaluate("() => { const m=document.querySelector('main'); [m, document.scrollingElement].forEach(e=>{ if(e) e.scrollTop=0; }); }"); page.waitForTimeout(300); } catch (Exception ignore) { } }
}
