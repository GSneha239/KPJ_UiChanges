package com.kpj.pages.ApplicationConfiguration_page.Admission_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Admission &gt; <b>Ward</b> ("Ward Master") — Page Object, rewritten against
 * the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box (link text "Ward Master",
 * {@code /ipd/masters/ward}). The Add form ({@code /ipd/masters/ward/new}) has <b>Code</b> ({@code #adm-code}),
 * <b>Remark</b> ({@code #adm-description}), a mandatory <b>Floor</b> {@code p-select} dropdown (same Floor
 * master values built earlier: "Basement Floor", "Ground Floor", "Level 1", ...), and optional Store/Gender
 * dropdowns, Critical Bed Shortage % and Age fields, and an "Allow Multiple Pre-Admission" checkbox.</p>
 *
 * <p><b>Confirmed genuine server defect</b>: {@code POST /api/ipd/masters/ward/save} returns HTTP 500 for
 * every submission, reproduced live twice with two entirely different Code/Remark/Floor combinations
 * (generic RFC 9110 problem-details body, no field-specific message) — not a data collision or a missing
 * optional field. The screen itself (fields, dropdown, navigation) works correctly up to Submit.</p>
 */
public class Ward extends BasePage {

    public Ward(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastRemark = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    private static final String[] REMARKS = {
            "Test Ward Alpha", "Test Ward Bravo", "Test Ward Charlie", "Test Ward Delta", "Test Ward Echo"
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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/ipd/masters/ward']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Ward Master");
        if (href.isEmpty()) { problems.add("menu search for \"Ward Master\" found no link"); return onList(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Ward Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onList(); i++) page.waitForTimeout(250);
        if (onList()) setRowsPerPageMax();
        return onList();
    }

    public boolean onList() { return page.url().toLowerCase().matches(".*/ipd/masters/ward/?(\\?.*)?$"); }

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

    public boolean onForm() { return page.url().toLowerCase().contains("/ipd/masters/ward/new") && page.locator("#adm-code").count() > 0; }

    // ---- the list -----------------------------------------------------------------------------------------------

    /** Every ward as {code, remark}; the list's columns are action, serial#, Code, Remark, bed count, Status. */
    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('table.tbl tbody tr')];"
                + " return rows.map(tr => { const tds=[...tr.querySelectorAll('td')].map(td=>norm(td.textContent)); return [tds[2]||'', tds[3]||'']; }); }");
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

    // ---- add form ----------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Ward form did not open (" + page.url() + ")");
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

    /** Fill a unique Code + Remark; {@code attempt} shifts both. */
    public String fillCodeAndRemark(int attempt) {
        problems.clear();
        String code = "WD" + String.format("%06d", Math.abs((System.nanoTime() + attempt * 7919L) % 1000000));
        String remark = REMARKS[attempt % REMARKS.length] + " " + code.substring(code.length() - 4);
        lastCode = code;
        lastRemark = remark;
        boolean okCode = type("adm-code", code, "Code");
        boolean okRemark = type("adm-description", remark, "Remark");
        return "Code=" + (okCode ? code : "(failed)") + " | Remark=" + (okRemark ? remark : "(failed)");
    }

    /** Open the Floor dropdown and pick its first option. Returns the chosen text, or "" on failure. */
    public String selectFloor() {
        Locator trigger = page.locator("main .p-select-dropdown").first();
        try { trigger.click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception e) { problems.add("the Floor dropdown could not be opened"); return ""; }
        Locator options = page.locator("li[role=option]");
        int count = 0;
        for (int i = 0; i < 30 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
        if (count == 0) { problems.add("no Floor options were available"); return ""; }
        Locator chosen = options.first();
        String text = chosen.textContent();
        try { chosen.click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception e) { problems.add("the Floor option could not be clicked"); return ""; }
        page.waitForTimeout(300);
        return text == null ? "" : text.trim();
    }

    // ---- submit ------------------------------------------------------------------------------------------------

    public String submitAndGetToast() {
        lastToast = "";
        try {
            page.locator("button:has-text('Submit')").first().click(new Locator.ClickOptions().setTimeout(6000));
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
