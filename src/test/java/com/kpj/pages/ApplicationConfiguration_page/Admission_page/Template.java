package com.kpj.pages.ApplicationConfiguration_page.Admission_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Admission &gt; <b>Template</b> ("Discharge Template Master") — Page
 * Object, rewritten against the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box (link text exactly "Template",
 * {@code /ipd/masters/discharge-template}). The Add form ({@code /ipd/masters/discharge-template/new}) has
 * <b>Code</b> ({@code #dt-code}), <b>Description</b> ({@code #dt-desc}), a "Text Template" checkbox, a
 * mandatory <b>Template Type</b> checklist (at least one of Discharge/Referral/User Feedback/... must be
 * ticked), and an optional "Template Details" field-builder (Field Name / Control Binding / Parameter Name /
 * Font / Add-to-table) which is NOT required to save — confirmed live with a save of just Code + Description
 * + one Template Type tick, giving the toast "Template saved successfully".</p>
 */
public class Template extends BasePage {

    public Template(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastDescription = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    private static final String[] DESCRIPTIONS = {
            "Test Discharge Template", "Patient Summary Template", "Referral Letter Template",
            "Follow Up Instructions Template", "Discharge Advice Template", "Ward Transfer Template",
            "Nursing Handover Template", "Progress Note Draft Template"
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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/ipd/masters/discharge-template']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Template");
        if (href.isEmpty()) { problems.add("menu search for \"Template\" found no link"); return onList(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Template menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onList(); i++) page.waitForTimeout(250);
        if (onList()) setRowsPerPageMax();
        return onList();
    }

    public boolean onList() { return page.url().toLowerCase().matches(".*/ipd/masters/discharge-template/?(\\?.*)?$"); }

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
        return page.url().toLowerCase().contains("/ipd/masters/discharge-template/new") && page.locator("#dt-code").count() > 0;
    }

    // ---- the list ---------------------------------------------------------------------------------------------

    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('table.tbl tbody tr')];"
                + " return rows.map(tr => { const tds=[...tr.querySelectorAll('td')].map(td=>norm(td.textContent)); return [tds[1]||'', tds[2]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1))}); }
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

    private static boolean taken(List<String[]> rows, String code, String desc) {
        for (String[] r : rows) {
            if (!code.isEmpty() && r[0].trim().equalsIgnoreCase(code.trim())) return true;
            if (!desc.isEmpty() && r[1].trim().equalsIgnoreCase(desc.trim())) return true;
        }
        return false;
    }

    /** The Description base names are not reliably unique server-side even when they don't appear in the
     *  visible list (older/soft-deleted templates can still hold the name), so every candidate carries a
     *  timestamp-derived suffix to guarantee it has never been used before, regardless of what's on screen. */
    public String[] pickNew(List<String[]> rows, int skip) {
        long ts = System.currentTimeMillis() % 100000;
        String base = DESCRIPTIONS[skip % DESCRIPTIONS.length];
        String desc = "";
        for (int n = 0; n < 50 && desc.isEmpty(); n++) {
            String cand = base + " " + ((ts + skip * 50 + n) % 100000);
            if (!taken(rows, "", cand)) desc = cand;
        }
        String code = "";
        for (int n = 0; n < 50 && code.isEmpty(); n++) {
            String cand = "TPL" + ((ts + n) % 100000);
            if (!taken(rows, cand, "")) code = cand;
        }
        lastDescription = desc;
        lastCode = code;
        return new String[]{code, desc};
    }

    // ---- add form ----------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Template form did not open (" + page.url() + ")");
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

    public boolean enterCode(String code) { problems.clear(); return type("dt-code", code, "Code"); }

    public boolean enterDescription(String desc) { problems.clear(); return type("dt-desc", desc, "Description"); }

    /** Tick the first available Template Type checkbox (the checklist shown below "Text Template"; at least
     *  one is required to save). Returns its label, or "" if none could be ticked. */
    public String selectTemplateType() {
        Object r = page.evaluate("() => {" + JS + " const boxes=[...document.querySelectorAll('input[type=checkbox]')].filter(vis);"
                + " if(boxes.length<2) return ''; const cb=boxes[1]; const lbl=cb.closest('div'); const t=lbl? norm(lbl.textContent) : ''; cb.id='__tplTypeCb'; return t; }");
        String label = r == null ? "" : r.toString();
        if (label.isEmpty()) { problems.add("no Template Type checkbox was found"); return ""; }
        try { page.locator("#__tplTypeCb").click(new Locator.ClickOptions().setForce(true).setTimeout(5000)); }
        catch (Exception e) { problems.add("the Template Type checkbox could not be ticked"); return ""; }
        page.waitForTimeout(300);
        boolean checked = Boolean.TRUE.equals(page.evaluate("() => { const c=document.getElementById('__tplTypeCb'); return !!(c && c.checked); }"));
        return checked ? label : "";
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
        return (t.contains("success") || t.contains("saved") || t.contains("added")) && !rejectedAsDuplicate();
    }
}
