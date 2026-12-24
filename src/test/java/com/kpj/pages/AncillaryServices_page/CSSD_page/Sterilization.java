package com.kpj.pages.AncillaryServices_page.CSSD_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Sterilization</b> — READ-ONLY Page Object for the redesigned (L2) application.
 *
 * <p>Observed on nhistestl2.sancyberhad.com (23/12/2026):</p>
 * <ul>
 *   <li>Sidebar (nav "Main menu") Ancillary Services &gt; CSSD &gt; link {@code /ancillary/cssd/sterilization}. A typed URL reloads the app and
 *       signs the session out, so the link is always clicked.</li>
 *   <li>Filters "From Date" / "To Date" (dd/MM/yyyy, default today) and the Search button; {@code GET .../cssd/sterilization/list}.</li>
 *   <li>"List of Kit" is an AG Grid: Sterilization Date-Time, Code, Set, Sterilization Status, Action (buttons "Edit" for a Completed set,
 *       "Edit - Continue to ..." for an In Progress one, and "View Log History"); pager "1 to 25 of N".</li>
 *   <li>Clicking a set loads "List of Items - &lt;set&gt;" ({@code GET .../sterilization/items}).</li>
 *   <li>View Log History opens a dialog "Audit History - &lt;set&gt;" ({@code GET .../sterilization/{id}/log}).</li>
 *   <li>Edit on a Completed set opens {@code /ancillary/cssd/sterilization/{id}}: Store, four tabs, Back.</li>
 * </ul>
 *
 * <p><b>READ-ONLY.</b> Nothing here clicks New, Save, Print Sterilization Label, Continue or a Packed / Ready to Dispatch checkbox, and no
 * value is set except the two search dates and the grid's Code filter. Edit is clicked only on a Completed row.</p>
 */
public class Sterilization extends CssdScreen {

    public static final String ROUTE = "/ancillary/cssd/sterilization";
    public static final String LIST_API = "/ancillary/cssd/sterilization/list";
    public static final String ITEMS_API = "/ancillary/cssd/sterilization/items";
    public static final String LOG_API = "/ancillary/cssd/sterilization/{id}/log";
    /** Headings of the original expected result; the redesigned grid is compared against them. */
    public static final List<String> SET_HEADERS = List.of("Sterilization Date-Time", "Code", "Set Name", "Sterilization Status", "Edit", "View Log History");
    public static final List<String> ITEM_HEADERS = List.of("Type", "Code", "Item Name", "Packed", "Ready to Dispatch");
    public static final List<String> TABS = List.of("Add Set Details", "Indicator/Wrapper", "Sterilization Start", "Sterilization Completion");

    public Sterilization(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }

    private Locator itemsHeading() {
        return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*List of Items"))).first();
    }

    public Map<String, Boolean> listControls() {
        Map<String, Boolean> m = new LinkedHashMap<>();
        m.put("From Date", dateBox("From Date").isVisible());
        m.put("To Date", dateBox("To Date").isVisible());
        m.put("Search", button(main(), "Search").isVisible());
        m.put("List Of Set grid", page.locator(GRID).first().isVisible());
        m.put("List of Items grid", itemsHeading().isVisible());
        return m;
    }

    /** Clicks Search, waits for the list call and for the pager to show its records. */
    public Call search() {
        Call c = await(LIST_API, () -> button(main(), "Search").click(click()));
        if (c.rows >= 0) {
            long end = System.currentTimeMillis() + 10000;
            while (System.currentTimeMillis() < end && pagerTotal() != c.rows) page.waitForTimeout(300);
        }
        page.waitForTimeout(500);
        return c;
    }

    /** One row of the List of Kit grid as shown. */
    public static final class SetRow {
        public final int index; public final String code, name, dateTime, status;
        SetRow(int index, Map<?, ?> m) {
            this.index = index;
            this.code = s(m.get("Code")); this.name = s(m.get("Set") != null ? m.get("Set") : m.get("Set Name"));
            this.dateTime = s(m.get("Sterilization Date-Time")); this.status = s(m.get("Sterilization Status"));
        }
        public String key() { return code + "|" + dateTime; }
        public boolean completed() { return "Completed".equalsIgnoreCase(status); }
        @Override public String toString() { return code + " \"" + name + "\" (" + dateTime + ", " + status + ")"; }
        private static String s(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
    }

    /** Column headings of the grid, in display order. */
    public List<String> setHeaders() { return gridHeaders(); }

    public boolean filterCode(String text) { return filterColumn("Code", text); }

    /** Every row of the current page of the list. */
    public List<SetRow> pageRows() {
        List<SetRow> out = new ArrayList<>();
        for (Map<String, String> m : gridRows()) {
            SetRow row = new SetRow(Integer.parseInt(m.get("#")), m);
            if (!row.code.isEmpty()) out.add(row);
        }
        return out;
    }

    public void firstPage() {
        Locator f = pagerButton("First Page");
        if (f.isVisible() && f.isEnabled()) { f.click(click()); page.waitForTimeout(500); }
    }

    /** Every row of every page of the current result; the grid is left on page 1. */
    public List<SetRow> allRows() {
        firstPage();
        List<SetRow> all = new ArrayList<>(pageRows());
        for (int p = 1; p < 500; p++) {
            Locator next = pagerButton("Next Page");
            if (!next.isVisible() || !next.isEnabled()) break;
            next.click(click());
            page.waitForTimeout(700);
            all.addAll(pageRows());
        }
        firstPage();
        return all;
    }

    /** Selects a set the way a user does — clicks its Code cell — and waits for its List of Items call. */
    public Call selectSet(SetRow set) {
        Locator cell = gridRow(set.index).locator(".ag-cell[col-id='" + colId("Code") + "']").first();
        Call c = await(ITEMS_API, () -> cell.click(click()));
        page.waitForTimeout(1000);
        return c;
    }

    /** "List of Items - &lt;set&gt;" heading as shown. */
    public String itemsTitle() { return itemsHeading().innerText().replaceAll("\\s+", " ").trim(); }

    /** The List of Items table: its headings and one map per item row. */
    public static final class Items {
        public final List<String> headers = new ArrayList<>();
        public final List<Map<String, String>> rows = new ArrayList<>();
        public String text = "";
    }

    public Items items() {
        Items it = new Items();
        Object r = page.evaluate("() => { const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
                + " const h=[...document.querySelectorAll('main h1,main h2,main h3,main h4,main h5,main h6,main [role=heading]')].find(x=>/^List of Items/.test(norm(x.textContent)));"
                + " let box=h; while(box && !box.querySelector('table')) box=box.parentElement; if(!box) return null; const t=box.querySelector('table');"
                + " const heads=[...t.querySelectorAll('thead th')].map(x=>norm(x.textContent));"
                + " const rows=[...t.querySelectorAll('tbody tr')].map(tr=>[...tr.querySelectorAll('td')].map(td=>norm(td.textContent))).filter(c=>c.length>=heads.length-1 && c.length>1);"
                + " return {heads, rows, text: norm(box.innerText)}; }");
        if (r instanceof Map) {
            Map<?, ?> m = (Map<?, ?>) r;
            it.headers.addAll(strings(m.get("heads")));
            it.text = String.valueOf(m.get("text"));
            for (Object o : (List<?>) m.get("rows")) {
                List<String> cells = strings(o);
                Map<String, String> row = new LinkedHashMap<>();
                for (int i = 0; i < cells.size() && i < it.headers.size(); i++) row.put(it.headers.get(i), cells.get(i));
                it.rows.add(row);
            }
        }
        return it;
    }

    // ================================================================ View Log History

    public static final class History {
        public Call call = new Call();
        public boolean shown, closed;
        public String title = "", error = "";
        public final List<String> rows = new ArrayList<>();
        @Override public String toString() {
            return (shown ? "popup \"" + title + "\" shown with " + rows.size() + " row(s)" : "popup NOT shown") + "; history call " + call
                    + (rows.isEmpty() ? "" : "; rows " + rows) + (error.isEmpty() ? "" : "; " + error);
        }
    }

    private Locator dialog() { return page.getByRole(AriaRole.DIALOG).first(); }

    /** Clicks the set's View Log History button and reads the Audit History popup. Leaves it open — call {@link #closeHistory(History)}. */
    public History openHistory(SetRow set) {
        History h = new History();
        Locator eye = button(gridRow(set.index), "View Log History").first();
        h.call = await("/ancillary/cssd/sterilization/\\d+/log", () -> eye.click(click()));
        try { dialog().waitFor(new Locator.WaitForOptions().setTimeout(10000)); h.shown = true; }
        catch (Exception e) { h.error = "the Audit History popup did not appear (" + firstLine(e) + ")"; return h; }
        page.waitForTimeout(800);
        Matcher m = Pattern.compile("Audit History[^\\n]*").matcher(dialog().innerText());
        if (m.find()) h.title = m.group().trim();
        for (String s : dialog().locator("tbody tr").allInnerTexts()) {
            String line = s.replaceAll("\\s+", " ").trim();
            if (line.matches(".*\\d{1,2}/\\d{1,2}/\\d{4}.*")) h.rows.add(line);
        }
        return h;
    }

    /** Closes the popup with its close button (the X in its header). */
    public void closeHistory(History h) {
        try {
            dialog().evaluate("d => { const b=d.querySelector('.p-dialog-close-button,.p-dialog-header-close,.btn-close,button[aria-label*=close i]')"
                    + " || [...d.querySelectorAll('button')].find(x=>!x.textContent.trim()); if(b) b.setAttribute('data-ster-close','1'); }");
            page.locator("[data-ster-close]").first().click(click());
            page.getByRole(AriaRole.DIALOG).first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN).setTimeout(8000));
            h.closed = true;
        } catch (Exception e) {
            h.error = (h.error.isEmpty() ? "" : h.error + "; ") + "the popup did not close (" + firstLine(e) + ")";
        }
        page.waitForTimeout(300);
    }

    // ================================================================ completed-set view (read-only inspection)

    public static final class Control {
        public final String tab, name, shown; public final boolean editable;
        Control(String tab, String name, String shown, boolean editable) { this.tab = tab; this.name = name; this.shown = shown; this.editable = editable; }
        @Override public String toString() { return tab + " / " + name + (shown.isEmpty() ? "" : " = \"" + shown + "\""); }
    }

    public static final class UserField {
        public String shown = "", modelId = ""; public boolean present;
        public boolean blank() { return !present || shown.isEmpty() || shown.matches("(?i)^-*\\s*select\\s*-*$"); }
        @Override public String toString() {
            return !present ? "(field not found)" : "shows \"" + shown + "\" (selected option value " + (modelId.isEmpty() ? "none" : modelId) + ")";
        }
    }

    public static final class Completed {
        public SetRow set; public boolean opened; public String error = "", route = "", banner = "";
        public final List<Control> controls = new ArrayList<>();
        public final List<String> tabsSeen = new ArrayList<>();
        public String storeShown = ""; public boolean storeFound, storeEditable;
        public UserField startBy = new UserField(), endBy = new UserField();
        public List<Control> editable() { List<Control> l = new ArrayList<>(); for (Control c : controls) if (c.editable) l.add(c); return l; }
    }

    private UserField userField(String label) {
        UserField u = new UserField();
        Object r = page.evaluate("(n) => {" + FIELD_JS + " const e=field(n); if(!e) return null;"
                + " return [shownOf(e), e.value==null ? '' : String(e.value).replace(/^\\d+:\\s*/,'')]; }", label);
        if (r instanceof List) {
            u.present = true;
            u.shown = String.valueOf(((List<?>) r).get(0));
            u.modelId = String.valueOf(((List<?>) r).get(1));
        }
        return u;
    }

    private Locator tab(String name) { return main().getByRole(AriaRole.TAB, new Locator.GetByRoleOptions().setName(Pattern.compile(name))).first(); }

    private void openTab(String name) {
        tab(name).click(click());
        page.waitForTimeout(800);
    }

    /**
     * Opens a COMPLETED set with its Edit button, walks the four tabs and records every field's state, the Store dropdown and the
     * Process Start By / End By dropdowns. Nothing is typed, chosen or clicked except Edit and the tab headers. Call {@link #back()} afterwards.
     */
    public Completed inspectCompleted(SetRow set) {
        Completed c = new Completed();
        c.set = set;
        if (!set.completed()) { c.error = "refused: " + set + " is not a Completed set"; return c; }
        try {
            // exact accessible name "Edit": the In Progress button is "Edit - Continue to ..." and is never matched
            button(gridRow(set.index), "Edit").first().click(click());
            page.waitForURL(Pattern.compile(".*" + ROUTE + "/\\d+.*"), new Page.WaitForURLOptions().setTimeout(30000));
            tab(TABS.get(3)).waitFor(new Locator.WaitForOptions().setTimeout(30000));
        } catch (Exception e) { c.error = "the completed-set view did not open (" + page.url() + "; " + firstLine(e) + ")"; return c; }
        page.waitForTimeout(2000);   // the record's values arrive after the dropdown lists
        c.opened = true;
        c.route = route();

        for (String name : TABS) {
            try { openTab(name); c.tabsSeen.add(name); }
            catch (Exception e) { c.tabsSeen.add(name + " (could not be opened: " + firstLine(e) + ")"); continue; }
            Object b = page.evaluate("() => { const t=[...document.querySelectorAll('main *')].filter(e=>e.getClientRects().length && /read-only/i.test(e.textContent));"
                    + " return t.length ? t[t.length-1].parentElement.textContent.replace(/\\s+/g,' ').trim().slice(0,200) : ''; }");
            if (c.banner.isEmpty()) c.banner = String.valueOf(b);
            Object r = page.evaluate("() => {" + FIELD_JS + " const store=field('Store'); const out=[];"
                    + " document.querySelectorAll('main input, main select, main textarea, main button').forEach(e=>{ if(!e.getClientRects().length || e.type==='hidden' || e===store) return;"
                    + "  const text=(e.textContent||'').replace(/\\s+/g,' ').trim();"
                    + "  if(e.tagName==='BUTTON' && (e.getAttribute('role')==='tab' || !/add|delete|remove|save|update|complete|start|continue/i.test(text))) return;"
                    + "  let name=e.getAttribute('aria-label') || (e.labels && e.labels[0] && e.labels[0].textContent) || '';"
                    + "  for(let p=e.parentElement,i=0; !name && p && i<3; i++,p=p.parentElement){ const l=p.querySelector('label'); if(l) name=l.textContent; }"
                    + "  if(e.tagName==='BUTTON') name='button '+text;"
                    + "  out.push([(name||e.getAttribute('formcontrolname')||e.tagName.toLowerCase()).replace(/[*\\s]+/g,' ').trim(), e.tagName==='BUTTON'?'':shownOf(e), editable(e)]); });"
                    + " return out; }");
            if (r instanceof List) for (Object o : (List<?>) r) {
                List<?> p = (List<?>) o;
                c.controls.add(new Control(name, String.valueOf(p.get(0)), String.valueOf(p.get(1)), Boolean.TRUE.equals(p.get(2))));
            }
            if (name.equals("Sterilization Start")) c.startBy = userField("Process Start By");
            if (name.equals("Sterilization Completion")) c.endBy = userField("Process End By");
        }
        Object st = page.evaluate("() => {" + FIELD_JS + " const e=field('Store'); return e ? [shownOf(e), editable(e)] : null; }");
        if (st instanceof List) {
            c.storeFound = true;
            c.storeShown = String.valueOf(((List<?>) st).get(0));
            c.storeEditable = Boolean.TRUE.equals(((List<?>) st).get(1));
        }
        return c;
    }

    /** Back from the completed-set view to the list. The list comes back with its dates reset to today and no data. */
    public boolean back() {
        if (onList()) return true;
        try { button(main(), "Back").first().click(click()); }
        catch (Exception e) { return false; }
        return waitForList(30000);
    }
}
