package com.kpj.pages.AncillaryServices_page.Equipment_page;

import com.kpj.pages.Inventory_page.ReadOnlyScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.SelectOption;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Ancillary Services &gt; Equipment Asset &gt; Preventive Maintenance on L2 (READ-ONLY). Fields are addressed by their visible label.
 * Every API call other than GET / HEAD / OPTIONS (sign-in excepted) is aborted in the browser, so nothing can be saved.
 */
public class PreventiveMaintenancePage extends ReadOnlyScreen {

    public static final String LIST_PATH = "/ancillary/preventive-maintenance";
    public static final String EQUIP_CODE = "Code";
    public static final String EQUIP_NAME = "Equipment Name";
    public static final String MAINT_DATE = "Maintenance Date";
    public static final String AMOUNT = "Amount Incurred";
    private static final String REMARK = "Remark";
    private static final String GRID = ".ag-root-wrapper";

    private boolean apiGuard;

    public PreventiveMaintenancePage(Page page) { super(page); }

    @Override
    public void installGuards() {
        super.installGuards();
        if (apiGuard) return;
        apiGuard = true;
        page.route("**/api/**", r -> {
            String method = r.request().method(), path = r.request().url().replaceFirst("^https?://[^/]+", "").replaceFirst("\\?.*$", "");
            if (List.of("GET", "HEAD", "OPTIONS").contains(method) || path.startsWith("/api/identity/")) { r.fallback(); return; }
            if (!path.startsWith("/api/config/")) blockedWrites.add(method + " " + path);
            r.abort("blockedbyclient");
        });
    }

    // ---------------------------------------------------------------- navigation

    private Locator main() { return page.locator("main").first(); }

    private Locator button(Locator scope, String name) {
        return scope.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
    }

    private Locator menu(String name) {
        return button(page.getByRole(AriaRole.NAVIGATION, new Page.GetByRoleOptions().setName("Main menu")), name);
    }

    private void clickMenuLink(String href) {
        Locator link = page.locator("a[href='" + href + "']").first();
        if (!link.isVisible()) {
            if (!menu("Ancillary Services").isVisible()) { page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")).first().click(); page.waitForTimeout(600); }
            if (!menu("Equipment Asset").isVisible()) { menu("Ancillary Services").click(); page.waitForTimeout(600); }
            if (!link.isVisible()) { menu("Equipment Asset").click(); page.waitForTimeout(600); }
        }
        link.click();
    }

    /** @return "" when the list is showing, otherwise what went wrong */
    public String navigateToList() {
        if (onList()) { hookAlerts(); return ""; }
        String why = "";
        for (int attempt = 0; attempt < 3; attempt++) {
            try { clickMenuLink(LIST_PATH); why = waitForList(); }
            catch (Exception e) { why = "the menu could not be used - " + String.valueOf(e.getMessage()).replaceAll("\\s+", " "); }
            if (why.isEmpty()) return "";
        }
        return why;
    }

    /** Leaves the screen and opens it again, so that nothing stays selected. */
    public String reopenList() {
        try { clickMenuLink("/ancillary/equipment-complaint-resolution"); page.waitForTimeout(2000); }
        catch (Exception ignore) { }
        return navigateToList();
    }

    public String waitForList() {
        for (int i = 0; i < 90 && !onList(); i++) page.waitForTimeout(500);
        if (!onList()) return "the list did not appear; the screen is " + page.url();
        page.waitForTimeout(2000);
        hookAlerts();
        return "";
    }

    private String path() { return page.url().replaceFirst("^https?://[^/]+", "").replaceFirst("\\?.*$", ""); }

    public boolean onList() { return LIST_PATH.equals(path()) && main().locator(GRID).first().isVisible(); }

    public boolean onForm() { return path().startsWith(LIST_PATH + "/"); }

    public String routeHash() { return path(); }

    public String title() {
        try { return main().getByRole(AriaRole.HEADING).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    // ---------------------------------------------------------------- messages

    @Override
    public void hookAlerts() {
        page.evaluate("() => { window.__roAlerts = window.__roAlerts || []; if (window.__pmWatch) return; window.__pmWatch = true;"
                + " setInterval(() => { document.querySelectorAll('.p-toast-message,[role=alert],[class*=toast-message],[class*=snackbar],main .p-error,main .invalid-feedback')"
                + " .forEach(e => { const t=(e.innerText||'').replace(/\\s+/g,' ').trim(); if (t && t.length<300 && !window.__roAlerts.includes(t)) window.__roAlerts.push(t); }); }, 100); }");
    }

    @Override
    public void clearCaptured() {
        hookAlerts();
        page.evaluate("() => { window.__roAlerts = []; }");
    }

    // ---------------------------------------------------------------- fields

    private Locator label(String name) {
        return main().locator("label").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^\\s*" + name.replaceAll("[.*+?^${}()|\\[\\]\\\\/-]", "\\\\$0") + "\\s*\\*?\\s*$", Pattern.CASE_INSENSITIVE))).first();
    }

    private Locator control(String name, String css) {
        return label(name).locator("xpath=ancestor::*[.//input or .//textarea or .//select][1]").locator(css).first();
    }

    private Locator input(String name) { return control(name, "input,textarea"); }

    private Locator select(String name) { return control(name, "select"); }

    private static String chosen(Locator select) {
        return String.valueOf(select.evaluate("s => s.selectedIndex<0 ? '' : s.options[s.selectedIndex].textContent.trim()"));
    }

    private static List<String> optionTexts(Locator select) {
        List<String> out = new ArrayList<>();
        for (String s : select.locator("option").allTextContents()) out.add(s.trim());
        return out;
    }

    public String locationText() { return chosen(select("Location")); }

    public String locationEditability() { return "disabled=" + select("Location").isDisabled(); }

    public List<String> storeOptions() { return optionTexts(select("Store")); }

    public String fieldValue(String name) { try { return input(name).inputValue(); } catch (Exception e) { return ""; } }

    public String maxLength(String name) { String m = input(name).getAttribute("maxlength"); return m == null ? "none" : m; }

    public String typeInto(String name, String text) {
        Locator b = input(name);
        b.click();
        b.press("Control+a");
        b.press("Delete");
        b.pressSequentially(text, new Locator.PressSequentiallyOptions().setDelay(30));
        b.press("Tab");
        page.keyboard().press("Escape");
        page.waitForTimeout(400);
        return b.inputValue();
    }

    /** The value the box holds together with whether the screen marks it invalid. */
    public String modelValue(String name) {
        Locator b = input(name);
        return b.inputValue() + (String.valueOf(b.getAttribute("class")).contains("ng-invalid") ? " (marked invalid)" : "");
    }

    // ---------------------------------------------------------------- list grid

    public List<String> gridHeaders() {
        List<String> out = new ArrayList<>();
        for (String s : main().locator(GRID).first().locator(".ag-header-cell[col-id]").allInnerTexts()) if (!s.isBlank()) out.add(s.replaceAll("\\s+", " ").trim());
        return out;
    }

    public int gridRows() {
        Locator g = main().locator(GRID).first();
        return g.isVisible() ? g.locator(".ag-center-cols-container .ag-row").count() : -1;
    }

    public List<String> missingListControls() {
        List<String> missing = new ArrayList<>();
        if (!select("Location").isVisible()) missing.add("Location");
        if (storeOptions().size() < 2) missing.add("Store");
        if (!checkbox().isVisible()) missing.add("'Preventive Maintenance' checkbox");
        if (gridRows() < 0) missing.add("grid");
        if (!addButton().isVisible()) missing.add("Add");
        return missing;
    }

    private Locator checkbox() { return main().getByLabel(Pattern.compile("Preventive Maintenance", Pattern.CASE_INSENSITIVE)).first(); }

    private Locator addButton() {
        return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*Add", Pattern.CASE_INSENSITIVE))).first();
    }

    public static class ListLoad {
        public int rows = -1;
        public int status;
        public List<String> alerts = new ArrayList<>();
        @Override public String toString() {
            return (status == 0 ? "no list request" : "list request HTTP " + status) + ", " + rows + " row(s)" + (alerts.isEmpty() ? "" : ", messages " + alerts);
        }
    }

    private static boolean isRead(Response r) {
        return "GET".equals(r.request().method()) && r.url().contains("/api/") && !r.url().contains("/api/config/");
    }

    private Response read(Runnable action) {
        try { return page.waitForResponse(PreventiveMaintenancePage::isRead, new Page.WaitForResponseOptions().setTimeout(8000), action); }
        catch (Exception e) { return null; }
    }

    private ListLoad load(Runnable action) {
        ListLoad l = new ListLoad();
        clearCaptured();
        Response r = read(action);
        page.waitForTimeout(1200);
        l.status = r == null ? 0 : r.status();
        l.rows = gridRows();
        l.alerts = alerts();
        return l;
    }

    public ListLoad selectListStore(String store) {
        Locator s = select("Store");
        if (store.equals(chosen(s))) { s.selectOption(new SelectOption().setIndex(0)); page.waitForTimeout(800); }
        return load(() -> s.selectOption(new SelectOption().setLabel(store)));
    }

    public ListLoad setPreventiveCheckbox(boolean ticked) {
        if (checkbox().isChecked() == ticked) {
            ListLoad same = new ListLoad();
            same.status = 200;
            same.rows = gridRows();
            return same;
        }
        return load(() -> checkbox().click());
    }

    private Locator pageSize() { return main().locator(GRID).first().locator("select"); }

    public List<String> pageSizeOptions() { return pageSize().count() == 0 ? new ArrayList<>() : optionTexts(pageSize().first()); }

    public String selectedPageSize() { return pageSize().count() == 0 ? "" : chosen(pageSize().first()); }

    public String gridEmptyMessage() {
        Object r = page.evaluate("g => { const e=document.querySelector(g); if(!e) return ''; const t=e.innerText.replace(/\\s+/g,' ');"
                + " const m=t.match(/No Records Found!?|No Rows To Show/i); return m ? m[0] : ''; }", "main " + GRID);
        return String.valueOf(r);
    }

    private Locator headerCell(String header) {
        return main().locator(GRID).first().locator(".ag-header-cell[col-id]")
                .filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + header + "\\s*$", Pattern.CASE_INSENSITIVE))).first();
    }

    public String clickColumnHeader(String header) {
        headerCell(header).locator(".ag-header-cell-label, .ag-header-cell-text").first().click();
        page.waitForTimeout(1000);
        return "header click";
    }

    @SuppressWarnings("unchecked")
    public List<String> renderedColumn(String header) {
        String id = headerCell(header).getAttribute("col-id");
        Object r = page.evaluate("([g, id]) => [...document.querySelector(g).querySelectorAll('.ag-center-cols-container .ag-row')]"
                + ".sort((a,b)=>a.getAttribute('row-index')-b.getAttribute('row-index'))"
                + ".map(r=>{ const c=r.querySelector('[col-id=\"'+id+'\"]'); return c ? c.textContent.trim() : ''; })", List.of("main " + GRID, id));
        return r instanceof List ? new ArrayList<>((List<String>) r) : new ArrayList<>();
    }

    // ---------------------------------------------------------------- add / edit form

    private String openedForm() {
        for (int i = 0; i < 40 && !onForm(); i++) page.waitForTimeout(500);
        if (!onForm()) return "the screen stayed at " + path();
        page.waitForTimeout(2000);
        hookAlerts();
        return "";
    }

    public String clickAdd() {
        try { addButton().click(); } catch (Exception e) { return String.valueOf(e.getMessage()); }
        return openedForm();
    }

    public String clickEditOnFirstRow() {
        try { main().locator(GRID + " .ag-row[row-index='0'] button, " + GRID + " .ag-row[row-index='0'] a").last().click(); }
        catch (Exception e) { return String.valueOf(e.getMessage()); }
        return openedForm();
    }

    public String clickBack() {
        try { button(main(), "Back").first().click(); } catch (Exception e) { return String.valueOf(e.getMessage()); }
        return waitForList();
    }

    /** The visible labels, "*" added when the star is drawn by style, and the two allocation switches. */
    @SuppressWarnings("unchecked")
    public List<String> formLabels() {
        Object r = page.evaluate("() => [...document.querySelectorAll('main label')].filter(l=>l.getClientRects().length).map(l=>{"
                + " let t=l.innerText.replace(/\\s+/g,' ').trim(); const star=[l,...l.querySelectorAll('*')].some(n=>(getComputedStyle(n,'::after').content||'').includes('*'));"
                + " return star && !t.includes('*') ? t+' *' : t; }).filter(Boolean)");
        List<String> out = r instanceof List ? new ArrayList<>((List<String>) r) : new ArrayList<>();
        for (String s : List.of("Inhouse", "Service Agent")) if (button(main(), s).first().isVisible()) out.add(s);
        return out;
    }

    public Map<String, Boolean> formControls() {
        Map<String, Boolean> c = new LinkedHashMap<>();
        for (String s : List.of("Location", "Store")) c.put(s, select(s).isVisible());
        for (String s : List.of(EQUIP_CODE, EQUIP_NAME, MAINT_DATE, AMOUNT, REMARK)) c.put(s, label(s).isVisible() && input(s).isVisible());
        for (String s : List.of("Search", "Inhouse", "Service Agent", "Save", "Back")) c.put(s, button(main(), s).first().isVisible());
        return c;
    }

    public static class SearchOutcome {
        public int status;
        public int matches;
        public String nameShown = "";
        public String selectedServiceItemId = "";
        public List<String> alerts = new ArrayList<>();
        @Override public String toString() {
            return (status == 0 ? "no search request" : "HTTP " + status) + ", " + matches + " match(es), Equipment Name '" + nameShown + "'"
                    + (alerts.isEmpty() ? "" : ", messages " + alerts);
        }
    }

    private static int records(String json) {
        try {
            com.google.gson.JsonElement e = com.google.gson.JsonParser.parseString(json);
            if (e.isJsonArray()) return e.getAsJsonArray().size();
            for (Map.Entry<String, com.google.gson.JsonElement> m : e.getAsJsonObject().entrySet())
                if (m.getValue().isJsonArray()) return m.getValue().getAsJsonArray().size();
        } catch (Exception ignore) { }
        return 0;
    }

    public SearchOutcome searchEquipment(String store, String code, String name) {
        SearchOutcome o = new SearchOutcome();
        if (store != null && !store.isEmpty()) select("Store").selectOption(new SelectOption().setLabel(store));
        typeInto(EQUIP_CODE, code == null ? "" : code);
        typeInto(EQUIP_NAME, name == null ? "" : name);
        clearCaptured();
        Response r = read(() -> button(main(), "Search").first().click());
        page.waitForTimeout(1500);
        if (r != null) {
            o.status = r.status();
            try { o.matches = records(r.text()); } catch (Exception ignore) { }
        }
        o.nameShown = fieldValue(EQUIP_NAME);
        o.alerts = alerts();
        return o;
    }

    public static class AgentDropdown {
        public boolean inHouseChecked, serviceAgentChecked, visible;
        public String label = "";
        public int options;
        public List<String> first = new ArrayList<>();
        @Override public String toString() { return "label '" + label + "', " + options + " option(s) " + first; }
    }

    public AgentDropdown chooseInHouse() { return allocation("Inhouse"); }

    public AgentDropdown chooseServiceAgent() { return allocation("Service Agent"); }

    private AgentDropdown allocation(String which) {
        button(main(), which).first().click();
        page.waitForTimeout(1500);
        AgentDropdown a = new AgentDropdown();
        for (String s : List.of("Employee", "Service Agent")) {
            if (!label(s).isVisible()) continue;
            Locator box = select(s);
            a.label = s;
            a.visible = box.isVisible();
            List<String> o = optionTexts(box);
            a.options = o.size();
            a.first = new ArrayList<>(o.subList(0, Math.min(8, o.size())));
            break;
        }
        a.inHouseChecked = which.equals("Inhouse") && a.label.equals("Employee");
        a.serviceAgentChecked = which.equals("Service Agent") && a.label.equals("Service Agent");
        return a;
    }

    public String fillRemark(String text) {
        Locator b = input(REMARK);
        b.fill(text);
        page.waitForTimeout(300);
        Object wide = page.evaluate("() => document.documentElement.scrollWidth > innerWidth + 2");
        return "kept=" + b.inputValue().length() + ", maxlength=" + maxLength(REMARK) + ", horizontalOverflow=" + wide;
    }

    public static class SaveOutcome {
        public List<String> alerts = new ArrayList<>();
        public List<String> writesAborted = new ArrayList<>();
        public boolean sentToServer() { return !writesAborted.isEmpty(); }
        @Override public String toString() {
            return (writesAborted.isEmpty() ? "no save request" : "save request (aborted) " + writesAborted) + ", messages " + alerts;
        }
    }

    /** Clicks Save while every write call is aborted in the browser; used only to see the validation messages. */
    public SaveOutcome clickSaveUnderGuard() {
        SaveOutcome s = new SaveOutcome();
        if (!guardVerified()) throw new IllegalStateException("the write guard is not active; Save was not clicked");
        clearCaptured();
        int before = blockedWrites.size();
        button(main(), "Save").first().click();
        Locator ask = page.getByRole(AriaRole.ALERTDIALOG).filter(new Locator.FilterOptions().setHasText(Pattern.compile("\\?"))).last();
        try {
            ask.waitFor(new Locator.WaitForOptions().setTimeout(2500));
            button(ask, "Yes").click();
        } catch (Exception none) { }
        page.waitForTimeout(3000);
        synchronized (blockedWrites) {
            for (String w : blockedWrites.subList(before, blockedWrites.size())) s.writesAborted.add(w.length() > 220 ? w.substring(0, 220) + "..." : w);
        }
        s.alerts = alerts();
        return s;
    }

    public int faviconStatus() {
        try { return ((Number) page.evaluate("async () => (await fetch('/favicon.ico')).status")).intValue(); }
        catch (Exception e) { return 0; }
    }
}
