package com.kpj.pages.ApplicationConfiguration_page.Admission_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Admission &gt; <b>Infection Type Master</b> — Page Object, rewritten
 * against the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box (link text "Infection Type Master",
 * {@code /ipd/masters/infection-type} — distinct from the "Infection Type" common master at
 * {@code /masters/common/infection-type}). The Add form ({@code /ipd/masters/infection-type/new}) has
 * <b>Code</b> ({@code #it-code}), <b>Name</b> ({@code #it-name}), an optional "Infection Type" dropdown, and
 * an optional "Template Details" field-builder (Field Name / Control Binding / Need Checkbox / Add-to-table)
 * which is NOT required to save — confirmed live with a save of just Code + Name, giving the toast
 * "Infection saved succesfully" (the app's own spelling).</p>
 */
public class InfectionTypeMaster extends BasePage {

    public InfectionTypeMaster(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastName = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    private static final String[] NAMES = {
            "Test Infection Type", "Hospital Acquired Infection", "Catheter Associated Infection",
            "Ventilator Associated Pneumonia", "Bloodstream Infection", "Urinary Tract Infection",
            "Wound Infection", "Respiratory Tract Infection"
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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/ipd/masters/infection-type']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Infection Type Master");
        if (href.isEmpty()) { problems.add("menu search for \"Infection Type Master\" found no link"); return onList(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Infection Type Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onList(); i++) page.waitForTimeout(250);
        if (onList()) setRowsPerPageMax();
        return onList();
    }

    public boolean onList() { return page.url().toLowerCase().matches(".*/ipd/masters/infection-type/?(\\?.*)?$"); }

    /** The list is paginated (25 rows by default); widen it so a just-saved row that sorts past page 1 is
     *  still visible to {@link #existing()}. */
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

    public boolean onForm() {
        return page.url().toLowerCase().contains("/ipd/masters/infection-type/new") && page.locator("#it-code").count() > 0;
    }

    // ---- the list ---------------------------------------------------------------------------------------------

    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('table.tbl tbody tr')];"
                + " return rows.map(tr => { const tds=[...tr.querySelectorAll('td')].map(td=>norm(td.textContent)); return [tds[1]||'', tds[2]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1))}); }
        return out;
    }

    public List<String[]> awaitExisting() {
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < 80 && rows.isEmpty(); i++) { rows = existing(); if (rows.isEmpty()) page.waitForTimeout(250); }
        return rows;
    }

    /** Types {@code code} into the list's own "Filter Code" column-filter box (confirmed live:
     *  {@code input[aria-label='Filter Code']} in the table's filter row) and returns the matching rows —
     *  more reliable than scanning every page for a just-saved row. */
    public List<String[]> searchByCode(String code) {
        try {
            Locator filter = page.locator("input[aria-label='Filter Code']");
            filter.first().click(new Locator.ClickOptions().setTimeout(5000));
            filter.first().fill(code, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1000);
        return existing();
    }

    private static boolean taken(List<String[]> rows, String code, String name) {
        for (String[] r : rows) {
            if (!code.isEmpty() && r[0].trim().equalsIgnoreCase(code.trim())) return true;
            if (!name.isEmpty() && r[1].trim().equalsIgnoreCase(name.trim())) return true;
        }
        return false;
    }

    public String[] pickNew(List<String[]> rows, int skip) {
        String name = "";
        int seen = 0;
        for (int round = 0; round < 50 && name.isEmpty(); round++) {
            for (String base : NAMES) {
                String cand = round == 0 ? base : base + " (" + (round + 1) + ")";
                if (taken(rows, "", cand)) continue;
                if (seen++ < skip) continue;
                name = cand;
                break;
            }
        }
        String code = "";
        long ts = System.currentTimeMillis() % 100000;
        for (int n = 0; n < 50 && code.isEmpty(); n++) {
            String cand = "IT" + ((ts + n) % 100000);
            if (!taken(rows, cand, "")) code = cand;
        }
        lastName = name;
        lastCode = code;
        return new String[]{code, name};
    }

    // ---- add form ----------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Infection Type Master form did not open (" + page.url() + ")");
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

    public boolean enterCode(String code) { problems.clear(); return type("it-code", code, "Code"); }

    public boolean enterName(String name) { problems.clear(); return type("it-name", name, "Name"); }

    /** Confirmed live: despite "Template Details" looking optional, Submit with ONLY Code + Name returns a
     *  success toast but the record is never actually persisted. Adding at least one Field Name + Control
     *  Binding row here (via the section's OWN "Add" button, before the main Submit) is what makes the save
     *  genuinely stick — reproduced live: without it "IT38486"/"773" never appeared in the table even via a
     *  direct Code-filter search; with it "TD8556" appeared immediately. */
    public boolean addTemplateDetailRow(String fieldName, String controlBinding) {
        problems.clear();
        try {
            Locator fieldNameEl = page.locator("#it-fn");
            fieldNameEl.click(new Locator.ClickOptions().setTimeout(5000));
            fieldNameEl.fill("", new Locator.FillOptions().setTimeout(5000));
            fieldNameEl.pressSequentially(fieldName, new Locator.PressSequentiallyOptions().setDelay(30));
        } catch (Exception e) { problems.add("the Template Details Field Name could not be typed"); return false; }

        try {
            Locator dds = page.locator(".p-select-dropdown");
            dds.nth(1).click(new Locator.ClickOptions().setTimeout(6000));
            Locator options = page.locator("li[role=option]");
            int count = 0;
            for (int i = 0; i < 30 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
            boolean picked = false;
            for (int i = 0; i < count && !picked; i++) {
                String t = options.nth(i).textContent();
                if (t != null && t.trim().equals(controlBinding)) { options.nth(i).click(new Locator.ClickOptions().setTimeout(5000)); picked = true; }
            }
            if (!picked) { problems.add("the Control Binding option \"" + controlBinding + "\" was not found"); return false; }
        } catch (Exception e) { problems.add("the Control Binding dropdown could not be used"); return false; }
        page.waitForTimeout(400);

        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Template Details Add button could not be clicked"); return false; }
        page.waitForTimeout(600);
        return ok();
    }

    // ---- submit ------------------------------------------------------------------------------------------------

    public String submitAndGetToast() {
        problems.clear();
        lastToast = "";
        try {
            page.locator("button[type=submit]:has-text('Submit'), button:has-text('Submit')").first().click(new Locator.ClickOptions().setTimeout(6000));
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
        return (t.contains("success") || t.contains("succes") || t.contains("saved") || t.contains("added")) && !rejectedAsDuplicate();
    }
}
