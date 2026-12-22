package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Department Group</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box for "Department Group"
 * ({@code /billing/department-groups}). The Add form ({@code /billing/department-groups/new}) is just two
 * cascading-free PrimeNG {@code p-select} dropdowns in document order — <b>Department</b> (confirmed live
 * with 100+ options, e.g. "Cardiology") and <b>Group</b> (confirmed live with the same service-group list
 * used elsewhere, e.g. "Bed") — then <b>Submit</b> ({@code type="submit"}, a real {@code <button>}). A
 * successful save shows "Department Group Saved Successfully" and returns to the list, which renders as an
 * <b>ag-Grid</b> (not {@code table.tbl}) with columns Department, Group, Status — confirmed live with a real
 * save (Cardiology / Bed).</p>
 */
public class DepartmentGroup extends BasePage {

    public DepartmentGroup(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastDepartment = "", lastGroup = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    private static boolean isPlaceholder(String text) {
        return text == null || text.isEmpty() || text.trim().equalsIgnoreCase("No results found");
    }

    // ---- navigation ------------------------------------------------------------------------------------------

    private String searchMenuFor(String query) {
        Locator search = page.locator("input[aria-label='Search menu'], input[placeholder='Search menu']");
        boolean searchVisible = Boolean.TRUE.equals(page.evaluate("() => {" + JS
                + " const e=[...document.querySelectorAll(\"input[aria-label='Search menu'], input[placeholder='Search menu']\")][0]; return !!e && vis(e); }"));
        if (!searchVisible) {
            try {
                Locator toggle = page.locator("button[aria-label='Toggle menu']");
                if (toggle.count() > 0) toggle.first().click(new Locator.ClickOptions().setTimeout(5000));
            } catch (Exception ignore) { }
            page.waitForTimeout(400);
        }
        try {
            search.first().click(new Locator.ClickOptions().setTimeout(5000));
            search.first().fill(query, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { problems.add("the sidebar menu search box could not be used"); return ""; }
        page.waitForTimeout(600);
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/department-groups']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Department Group");
        if (href.isEmpty()) { problems.add("menu search for \"Department Group\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Department Group menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/department-groups/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/billing/department-groups/new"); }

    public String currentScreen() { return page.url(); }

    // ---- the list (ag-Grid) --------------------------------------------------------------------------------

    /** Every row as {department, group}; columns are Department, Group, Status. */
    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row')];"
                + " return rows.map(row => { const tds=[...row.querySelectorAll('.ag-cell')].map(td=>norm(td.textContent)); return [tds[0]||'', tds[1]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1))}); }
        return out;
    }

    /** Uses the list page's own global "Search" box (confirmed live: filters the ag-Grid across all pages)
     *  so a row can be found regardless of pagination. */
    public boolean foundInList(String department, String group) {
        try {
            Locator search = page.locator("input[placeholder='Search']").first();
            search.click(new Locator.ClickOptions().setTimeout(5000));
            search.fill(department, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return false; }
        page.waitForTimeout(1000);
        for (String[] r : existing()) if (r[0].equalsIgnoreCase(department) && r[1].equalsIgnoreCase(group)) return true;
        return false;
    }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("a:has-text('Add'), button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Department Group form did not open (" + page.url() + ")");
        return ok();
    }

    // ---- fill ----------------------------------------------------------------------------------------------

    /** Opens the {@code index}-th dropdown and returns the text of every real (non-placeholder) option. */
    private List<String> dropdownOptions(int index, String what) {
        Locator trigger = page.locator("main .p-select-dropdown").nth(index);
        try { trigger.click(new Locator.ClickOptions().setTimeout(6000)); }
        catch (Exception e) { problems.add("the " + what + " dropdown could not be opened"); return List.of(); }
        Locator options = page.locator("li[role=option]");
        int count = 0;
        for (int i = 0; i < 30 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
        List<String> texts = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String t = options.nth(i).textContent();
            if (!isPlaceholder(t)) texts.add(t.trim());
        }
        return texts;
    }

    private boolean clickOptionByText(String text, String what) {
        Locator options = page.locator("li[role=option]");
        int count = options.count();
        for (int i = 0; i < count; i++) {
            String t = options.nth(i).textContent();
            if (t != null && t.trim().equals(text)) {
                try { options.nth(i).click(new Locator.ClickOptions().setTimeout(5000)); }
                catch (Exception e) { problems.add("the " + what + " option \"" + text + "\" could not be clicked"); return false; }
                page.waitForTimeout(500);
                return true;
            }
        }
        problems.add("the " + what + " option \"" + text + "\" was not found");
        return false;
    }

    /** Picks the {@code departmentOrdinal}-th real Department option and the FIRST real Group option
     *  ("Bed", confirmed live, if present). {@code departmentOrdinal} shifts on retry after "already exists". */
    public String fillDetails(int attempt) {
        problems.clear();
        List<String> depts = dropdownOptions(0, "Department");
        if (depts.isEmpty()) { problems.add("the Department dropdown had no real options"); return "Department=(none) | Group=(none)"; }
        String dept = depts.get(attempt % depts.size());
        boolean okDept = clickOptionByText(dept, "Department");
        lastDepartment = okDept ? dept : "";

        // Confirmed live: "Bed" is already assigned to most departments in this environment's seed data, so
        // always preferring it (as an earlier version of this method did) exhausts every retry on the SAME
        // already-taken Group. Vary the Group by attempt too, same as the Department, for real variety.
        List<String> groups = okDept ? dropdownOptions(1, "Group") : List.of();
        String group = groups.isEmpty() ? "" : groups.get(attempt % groups.size());
        boolean okGroup = !group.isEmpty() && clickOptionByText(group, "Group");
        lastGroup = okGroup ? group : "";

        return "Department=" + (okDept ? dept : "(failed)") + " | Group=" + (okGroup ? group : "(failed)");
    }

    // ---- submit ------------------------------------------------------------------------------------------------

    public String submitAndGetToast() {
        lastToast = "";
        try {
            page.locator("button[type=submit]:has-text('Submit')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Submit button could not be clicked"); return ""; }
        for (int i = 0; i < 60 && lastToast.isEmpty(); i++) {
            lastToast = readToast();
            if (lastToast.isEmpty()) page.waitForTimeout(250);
        }
        return lastToast;
    }

    private String readToast() {
        Object r = page.evaluate("() => {" + JS + " const t=[...document.querySelectorAll('.toast')].filter(vis)[0]; return t? norm(t.textContent) : ''; }");
        return r == null ? "" : r.toString();
    }

    public boolean rejectedAsDuplicate() {
        String t = lastToast.toLowerCase();
        return t.contains("already") || t.contains("exist") || t.contains("duplicate") || t.contains("mapped");
    }

    public boolean saveSucceeded() {
        String t = lastToast.toLowerCase();
        return (t.contains("success") || t.contains("saved")) && !rejectedAsDuplicate();
    }
}
