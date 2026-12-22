package com.kpj.pages.ApplicationConfiguration_page.Admission_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Admission &gt; <b>Bed Class</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box ({@code /ipd/masters/bed-class}). The
 * Add form ({@code /ipd/masters/bed-class/new}) has <b>Bed Class Code</b> ({@code #bc-code}) and
 * <b>Room Type</b> ({@code #bc-name}, a plain text field despite the label), an optional Encounter Type
 * dropdown, a 1-row <b>Location</b> table and a ~550-row <b>Pricing Policy</b> table. Both tables'
 * checkboxes carry no id — only {@code aria-label="Select <name>"} — and their paired text boxes are
 * {@code aria-label="Order Number <name>"} / {@code aria-label="Standard Deposit <name>"}. A successful
 * save shows {@code div.success.toast} and returns to the list.</p>
 */
public class BedClass extends BasePage {

    public BedClass(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastRoomType = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    /** Realistic room-type names — a retry after "already exists" must still read like real data. */
    private static final String[] ROOM_TYPES = {
            "Deluxe Suite", "General Ward", "ICU Room", "Semi-Private Room", "VIP Suite",
            "Executive Room", "Isolation Room", "Family Room"
    };

    // ---- navigation (same pattern confirmed live on Room Type / Admission CheckList) -------------------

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
        String href = searchMenuFor("Bed Class");
        if (href.isEmpty()) { problems.add("menu search for \"Bed Class\" found no link"); return onBedClassScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Bed Class menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onBedClassScreen(); i++) page.waitForTimeout(250);
        if (onBedClassScreen()) setRowsPerPageMax();
        return onBedClassScreen();
    }

    public boolean onBedClassScreen() { return page.url().toLowerCase().matches(".*/ipd/masters/bed-class/?(\\?.*)?$"); }

    public boolean onForm() {
        return page.url().toLowerCase().contains("/ipd/masters/bed-class/new") && page.locator("#bc-code").count() > 0;
    }

    public String dumpScreen() { return "url=" + page.url(); }
    public String dumpAddForm() { return "url=" + page.url(); }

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

    /** Every bed class as {code, roomType}; the list's columns are action, Code, Room Type, Status. */
    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('table.tbl tbody tr')];"
                + " return rows.map(tr => { const tds=[...tr.querySelectorAll('td')].map(td=>norm(td.textContent)); return [tds[1]||'', tds[2]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1))}); }
        return out;
    }

    /** Types {@code code} into the list's own "Filter Bed Class Code" column-filter box (confirmed live:
     *  {@code input[aria-label='Filter Bed Class Code']} — this screen labels it with the full column name,
     *  not the generic "Filter Code" used by the other Admission-module screens) and returns the matching
     *  rows — more reliable than scanning every page for a just-saved row. */
    public List<String[]> searchByCode(String code) {
        try {
            Locator filter = page.locator("input[aria-label='Filter Bed Class Code']");
            filter.first().click(new Locator.ClickOptions().setTimeout(5000));
            filter.first().fill(code, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1000);
        return existing();
    }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Bed Class form did not open (" + page.url() + ")");
        return ok();
    }

    // ---- fill Bed Class Code + Room Type -----------------------------------------------------------------

    private boolean type(String id, String value, String what) {
        Locator in = page.locator("#" + id);
        try {
            in.scrollIntoViewIfNeeded();
            in.click(new Locator.ClickOptions().setTimeout(5000));
            in.fill("", new Locator.FillOptions().setTimeout(5000));
            in.pressSequentially(value, new Locator.PressSequentiallyOptions().setDelay(30));
        } catch (Exception e) { problems.add("the " + what + " could not be typed"); return false; }
        page.waitForTimeout(300);
        return true;
    }

    /**
     * Fill a unique <b>Bed Class Code</b> and a realistic <b>Room Type</b>. {@code attempt} shifts both
     * values so a retry after an "already exists" toast submits genuinely different details.
     */
    public String fillBedClassDetails(int attempt) {
        String code = "BC" + String.format("%06d", Math.abs((System.nanoTime() + attempt * 7919L) % 1000000));
        lastCode = code;
        lastRoomType = ROOM_TYPES[attempt % ROOM_TYPES.length] + " "
                + java.time.LocalDateTime.now().plusSeconds(attempt).format(java.time.format.DateTimeFormatter.ofPattern("ddHHmmss"));
        boolean okCode = type("bc-code", code, "Bed Class Code");
        boolean okName = type("bc-name", lastRoomType, "Room Type");
        return "BedClassCode=" + (okCode ? code : "(failed)") + " | RoomType=" + (okName ? lastRoomType : "(failed)");
    }

    // ---- Location table (1 confirmed row) ------------------------------------------------------------------

    /** Tick the Location table's (only) Select checkbox. Returns the ticked location's name, or "" if none. */
    public String selectLocation() {
        Locator cb = page.locator("main table").nth(0).locator("tbody tr input[type=checkbox]").first();
        for (int i = 0; i < 30 && cb.count() == 0; i++) page.waitForTimeout(500);
        if (cb.count() == 0) { problems.add("no Location checkbox found"); return ""; }
        String label = String.valueOf(cb.getAttribute("aria-label"));
        String name = label.replaceFirst("(?i)^select ", "");
        try { cb.click(new Locator.ClickOptions().setForce(true).setTimeout(5000)); }
        catch (Exception e) { problems.add("the Location checkbox could not be ticked"); return ""; }
        page.waitForTimeout(400);
        return Boolean.TRUE.equals(cb.isChecked()) ? name : "";
    }

    // ---- Pricing Policy table (~550 rows) ----------------------------------------------------------------------

    public String selectPricingPolicy() { return selectPricingPolicy(0); }

    /**
     * Tick the {@code ordinal}-th Pricing Policy row (0-based, wrapping) after un-ticking any other, then
     * fill that row's Standard Deposit. Returns the ticked policy's name, or "" if none.
     */
    public String selectPricingPolicy(int ordinal) {
        page.evaluate("() => {" + JS + " const t=[...document.querySelectorAll('main table')][1]; if(!t) return;"
                + " t.querySelectorAll('tbody tr input[type=checkbox]:checked').forEach(c=>c.click()); }");
        page.waitForTimeout(300);
        Locator rows = page.locator("main table").nth(1).locator("tbody tr");
        int count = 0;
        for (int i = 0; i < 30 && count == 0; i++) { count = rows.count(); if (count == 0) page.waitForTimeout(500); }
        if (count == 0) { problems.add("no Pricing Policy rows found"); return ""; }
        int idx = ((ordinal % count) + count) % count;
        Locator row = rows.nth(idx);
        Locator cb = row.locator("input[type=checkbox]").first();
        String label = String.valueOf(cb.getAttribute("aria-label"));
        String name = label.replaceFirst("(?i)^select ", "");
        try { cb.click(new Locator.ClickOptions().setForce(true).setTimeout(5000)); }
        catch (Exception e) { problems.add("the Pricing Policy checkbox could not be ticked"); return ""; }
        page.waitForTimeout(300);
        try {
            Locator deposit = row.locator("input:not([type=checkbox])").first();
            if (deposit.count() > 0) deposit.fill("100", new Locator.FillOptions().setTimeout(3000));
        } catch (Exception ignore) { /* deposit is optional on some rows */ }
        page.waitForTimeout(200);
        return Boolean.TRUE.equals(cb.isChecked()) ? name : "";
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
}
