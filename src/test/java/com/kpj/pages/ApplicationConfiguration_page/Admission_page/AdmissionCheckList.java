package com.kpj.pages.ApplicationConfiguration_page.Admission_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Admission &gt; <b>Admission CheckList</b> — Page Object, rewritten
 * against the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box ({@code /ipd/masters/admission-checklist}),
 * same shared {@code app-adm-master-list}/{@code app-adm-simple-entry} components as Room Type. The list
 * table has Code, Remark, Mandatory and Status columns. The Add form ({@code /ipd/masters/admission-checklist/new})
 * has <b>Code</b> ({@code #adm-code}, free text, maxlength 10), <b>Remark</b> ({@code #adm-description}, a
 * textarea, maxlength 250) and a <b>Mandatory</b> checkbox (left untouched, as the old build also did). A
 * successful save shows {@code div.success.toast} and returns to the list.</p>
 */
public class AdmissionCheckList extends BasePage {

    public AdmissionCheckList(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastRemark = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    /** Realistic admission-checklist remarks to choose from. */
    private static final String[] REMARKS = {
            "Patient identification wristband applied", "Consent form signed and filed", "Vital signs recorded on admission",
            "Belongings inventory completed", "Admission orientation given to patient", "Fall risk assessment completed",
            "Allergy status confirmed with patient", "Next of kin details verified", "Admission notification sent to ward",
            "Baseline weight and height recorded"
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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll('nav a[href]')].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Admission Checklist");
        if (href.isEmpty()) { problems.add("menu search for \"Admission Checklist\" found no link"); return onList(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Admission Checklist menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onList(); i++) page.waitForTimeout(250);
        if (onList()) setRowsPerPageMax();
        return onList();
    }

    public boolean onList() { return page.url().toLowerCase().matches(".*/ipd/masters/admission-checklist/?(\\?.*)?$"); }

    public boolean onForm() {
        return page.url().toLowerCase().contains("/ipd/masters/admission-checklist/new")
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

    /** Every checklist item the list holds, as {code, remark, status}. */
    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('table.tbl tbody tr')];"
                + " return rows.map(tr => { const tds=[...tr.querySelectorAll('td')].map(td=>norm(td.textContent)); return [tds[1]||'', tds[2]||'', tds[4]||tds[3]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1)), String.valueOf(c.get(2))}); }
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

    private static boolean taken(List<String[]> rows, String code, String remark) {
        for (String[] r : rows) {
            if (!code.isEmpty() && r[0].trim().equalsIgnoreCase(code.trim())) return true;
            if (!remark.isEmpty() && r[1].trim().equalsIgnoreCase(remark.trim())) return true;
        }
        return false;
    }

    /** Choose a Code and Remark that neither collide with an existing row. */
    public String[] pickNew(List<String[]> rows, int skip) {
        String remark = "";
        int seen = 0;
        for (int round = 0; round < 50 && remark.isEmpty(); round++) {
            for (String base : REMARKS) {
                String cand = round == 0 ? base : base + " (" + (round + 1) + ")";
                if (taken(rows, "", cand)) continue;
                if (seen++ < skip) continue;
                remark = cand;
                break;
            }
        }
        String code = "";
        long ts = System.currentTimeMillis() % 100000;
        for (int n = 0; n < 50 && code.isEmpty(); n++) {
            String cand = "AC" + ((ts + n) % 100000);
            if (!taken(rows, cand, "")) code = cand;
        }
        lastRemark = remark;
        lastCode = code;
        return new String[]{code, remark};
    }

    // ---- add form ----------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Admission CheckList form did not open (" + page.url() + ")");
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

    public boolean enterRemark(String remark) { problems.clear(); return type("adm-description", remark, "Remark"); }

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
