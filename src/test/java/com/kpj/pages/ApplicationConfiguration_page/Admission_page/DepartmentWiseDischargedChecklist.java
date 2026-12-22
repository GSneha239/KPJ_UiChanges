package com.kpj.pages.ApplicationConfiguration_page.Admission_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.kpj.pages.BasePage;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Admission &gt; <b>Department Wise Discharged Checklist</b> — Page Object,
 * rewritten against the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box searching for "Department Wise"
 * ({@code /ipd/masters/department-discharge-checklist}). List columns are Code, Department, Remark, Status.
 * The Add form ({@code /ipd/masters/department-discharge-checklist/new}) has <b>Code</b> ({@code #adm-code}),
 * a single PrimeNG Department {@code p-select} dropdown (opened via {@code main .p-select-dropdown}, options
 * are real {@code li[role=option]} elements — some entries are non-selectable group separators are not
 * present here, unlike Auto Charges' Services list) and <b>Remark</b> ({@code #adm-remark}, a textarea). A
 * successful save shows {@code div.success.toast} and returns to the list.</p>
 */
public class DepartmentWiseDischargedChecklist extends BasePage {

    public DepartmentWiseDischargedChecklist(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastDepartment = "", lastRemark = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    private static final String[] REMARKS = {
            "Follow Up Appointment", "Medications Reviewed", "Equipment Returned", "Patient Education Given",
            "Referral Letter Prepared", "Vitals Recorded at Discharge", "Home Care Instructions Given",
            "Outstanding Bills Cleared", "Consent Forms Filed", "Final Assessment Completed"
    };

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href*='department-discharge-checklist']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Department Wise");
        if (href.isEmpty()) { problems.add("menu search for \"Department Wise\" found no link"); return onList(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Department Wise Discharged Checklist menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onList(); i++) page.waitForTimeout(250);
        if (onList()) setRowsPerPageMax();
        return onList();
    }

    public boolean onList() { return page.url().toLowerCase().matches(".*/ipd/masters/department-discharge-checklist/?(\\?.*)?$"); }

    public boolean onForm() {
        return page.url().toLowerCase().contains("/ipd/masters/department-discharge-checklist/new")
                && page.locator("#adm-code").count() > 0;
    }

    public void setRowsPerPageMax() {
        try {
            Locator sel = page.locator("select").filter(new Locator.FilterOptions().setHas(page.locator("option:text-is('100')")));
            if (sel.count() == 0) return;
            int before = page.locator("table.tbl tbody tr").count();
            sel.first().selectOption("100");
            for (int i = 0; i < 20; i++) {
                page.waitForTimeout(300);
                int now = page.locator("table.tbl tbody tr").count();
                if (now != before || now >= 26) break;
            }
        } catch (Exception ignore) { }
    }

    // ---- the list ---------------------------------------------------------------------------------------------

    /** Every item the list holds, as {code, department, remark, status}. */
    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('table.tbl tbody tr')];"
                + " return rows.map(tr => { const tds=[...tr.querySelectorAll('td')].map(td=>norm(td.textContent)); return [tds[1]||'', tds[2]||'', tds[3]||'', tds[4]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1)), String.valueOf(c.get(2)), String.valueOf(c.get(3))}); }
        return out;
    }

    /** Types {@code code} into the list's own "Filter Code" column-filter box (confirmed live:
     *  {@code input[aria-label='Filter Code']}) and returns the matching rows — more reliable than scanning
     *  every page for a just-saved row. */
    public List<String[]> searchByCode(String code) {
        try {
            Locator filter = page.locator("input[aria-label='Filter Code']");
            filter.first().click(new Locator.ClickOptions().setTimeout(5000));
            filter.first().fill(code, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1000);
        return existing();
    }

    public List<String[]> awaitExisting() {
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < 80 && rows.isEmpty(); i++) { rows = existing(); if (rows.isEmpty()) page.waitForTimeout(250); }
        return rows;
    }

    public String pagerText() {
        Object r = page.evaluate("() => { const m=(document.body.innerText||'').match(/\\d+\\s*[-\u2013]\\s*\\d+\\s*of\\s*\\d+/i); return m? m[0].replace(/\\s+/g,' ') : ''; }");
        return r == null ? "" : r.toString();
    }

    private static boolean codeTaken(List<String[]> rows, String code) {
        for (String[] r : rows) if (r[0].trim().equalsIgnoreCase(code.trim())) return true;
        return false;
    }

    /** Choose a Code and Remark; the Remark need not be globally unique here (several rows share one, e.g. "Follow Up Appointment"). */
    public String[] pickNew(List<String[]> rows, int skip) {
        String remark = REMARKS[Math.floorMod(skip, REMARKS.length)];
        String code = "";
        long ts = System.currentTimeMillis() % 100000;
        for (int n = 0; n < 50 && code.isEmpty(); n++) {
            String cand = "DW" + ((ts + n) % 100000);
            if (!codeTaken(rows, cand)) code = cand;
        }
        lastCode = code;
        lastRemark = remark;
        return new String[]{code, remark};
    }

    // ---- add form ----------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Department Wise Discharged Checklist form did not open (" + page.url() + ")");
        return ok();
    }

    private boolean type(String id, String value, String what) {
        Locator in = page.locator("#" + id);
        try {
            in.scrollIntoViewIfNeeded();
            in.click(new Locator.ClickOptions().setTimeout(5000));
            in.fill("", new Locator.FillOptions().setTimeout(5000));
            in.pressSequentially(value, new Locator.PressSequentiallyOptions().setDelay(30));
        } catch (Exception e) { problems.add("the " + what + " could not be typed"); return false; }
        page.waitForTimeout(300);
        String box = String.valueOf(page.evaluate("(i) => { const e=document.getElementById(i); return e? e.value : ''; }", id)).trim();
        if (!value.equals(box)) problems.add("the " + what + " box shows \"" + box + "\" instead of \"" + value + "\"");
        return ok();
    }

    public boolean enterCode(String code) { problems.clear(); return type("adm-code", code, "Code"); }

    public boolean enterRemark(String remark) { problems.clear(); return type("adm-remark", remark, "Remark"); }

    /** Open the Department dropdown and pick a random real option. */
    public String selectDepartment() {
        problems.clear();
        Locator trigger = page.locator("main .p-select-dropdown").first();
        try {
            trigger.scrollIntoViewIfNeeded();
            trigger.click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Department dropdown could not be opened"); return ""; }
        page.waitForTimeout(400);
        Locator options = page.locator("li[role=option]");
        int count;
        try { count = options.count(); } catch (Exception e) { count = 0; }
        if (count == 0) { problems.add("the Department dropdown opened but showed no options"); return ""; }
        int idx = (int) (Math.random() * count);
        String text;
        try {
            text = String.valueOf(options.nth(idx).textContent()).trim();
            options.nth(idx).click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Department option could not be clicked"); return ""; }
        page.waitForTimeout(300);
        lastDepartment = text;
        return text;
    }

    // ---- submit ------------------------------------------------------------------------------------------------

    public String submitAndGetToast() {
        problems.clear();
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
        return t.contains("already") || t.contains("exist") || t.contains("duplicate");
    }

    public boolean saveSucceeded() {
        String t = lastToast.toLowerCase();
        return (t.contains("success") || t.contains("added")) && !rejectedAsDuplicate();
    }
}
