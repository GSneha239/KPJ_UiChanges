package com.kpj.pages.ApplicationConfiguration_page.Admission_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Admission &gt; <b>Bed</b> ("Bed Master") — Page Object, rewritten against
 * the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box ({@code /ipd/masters/bed}). The Add
 * form ({@code /ipd/masters/bed/new}) has <b>Code</b> ({@code #bd-code}) and <b>Bed Number</b> ({@code #bd-no})
 * text fields, a pre-filled Location, and NINE PrimeNG {@code p-select} dropdowns in this fixed order: Bed
 * Type, Ward*, Room Type*, Room*, Bed Class*, Department, Sub Department, Bed Charge Service, Nursing Charge
 * Service — each opened via its own {@code div.p-select-dropdown} trigger and offering
 * {@code li[role=option].p-select-option} choices (Room Type/Room are NOT confirmed to cascade from Ward —
 * the same full option list appeared for every Ward tried). A Description text field ({@code #bd-rem}), a
 * "Non-Census (Lodger)" checkbox, a Bed Category radio pair, and an Amenities checklist (checkboxes with
 * only an {@code aria-label}, no id) follow. Save is {@code button[type=submit]}.</p>
 *
 * <p><b>Confirmed genuine server defect</b>: clicking Save consistently returns HTTP 500 from
 * {@code POST /api/ipd/masters/bed/save} — reproduced 4 times live with 4 entirely different, fully valid
 * combinations of required fields (different Ward, Room Type, Room and Bed Class each time, plus a fresh
 * Code/Bed Number every attempt). This rules out a data conflict; the endpoint itself is broken on this
 * environment.</p>
 */
public class Bed extends BasePage {

    public Bed(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastBedNumber = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    // dropdown-trigger indices, in the confirmed-live document order
    private static final int DD_WARD = 2, DD_ROOM_TYPE = 3, DD_ROOM = 4, DD_BED_CLASS = 5;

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/ipd/masters/bed']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Bed Master");
        if (href.isEmpty()) { problems.add("menu search for \"Bed Master\" found no link"); return onBedScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Bed Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onBedScreen(); i++) page.waitForTimeout(250);
        if (onBedScreen()) setRowsPerPageMax();
        return onBedScreen();
    }

    public boolean onBedScreen() { return page.url().toLowerCase().matches(".*/ipd/masters/bed/?(\\?.*)?$"); }

    public boolean onForm() {
        return page.url().toLowerCase().contains("/ipd/masters/bed/new") && page.locator("#bd-code").count() > 0;
    }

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

    /** Every bed as {code, bedNumber}; the list's columns are action, #, Ward, Code, Bed Number, ... Status. */
    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('table.tbl tbody tr')];"
                + " return rows.map(tr => { const tds=[...tr.querySelectorAll('td')].map(td=>norm(td.textContent)); return [tds[3]||'', tds[4]||'']; }); }");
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

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Bed Master form did not open (" + page.url() + ")");
        return ok();
    }

    // ---- custom (non-native) dropdowns --------------------------------------------------------------------

    /** Open the {@code index}-th dropdown trigger and click the first option containing {@code preferred}
     *  (or the first option at all, if {@code preferred} is null/not found). Returns the text actually picked. */
    private String pickDropdown(int index, String preferred, String what) {
        // Confirmed live: PrimeNG p-select - the trigger is a <div role="button" class="p-select-dropdown">,
        // not a real <button>; the panel's choices are <li role="option" class="p-select-option">.
        Locator trigger = page.locator("main .p-select-dropdown").nth(index);
        try { trigger.click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception e) { problems.add("the " + what + " dropdown could not be opened"); return ""; }
        Locator options = page.locator("[role=option]");
        int count = 0;
        for (int i = 0; i < 30 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
        if (count == 0) { problems.add("no options were available for " + what); return ""; }
        Locator chosen = null;
        if (preferred != null) {
            for (int i = 0; i < count; i++) {
                String t = options.nth(i).textContent();
                if (t != null && t.toLowerCase().contains(preferred.toLowerCase())) { chosen = options.nth(i); break; }
            }
        }
        if (chosen == null) chosen = options.first();
        String text = chosen.textContent();
        try { chosen.click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception e) { problems.add("the " + what + " option could not be clicked"); return ""; }
        page.waitForTimeout(300);
        return text == null ? "" : text.trim();
    }

    // ---- fill --------------------------------------------------------------------------------------------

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
     * Fill a unique <b>Code</b> + <b>Bed Number</b> and pick <b>Ward</b>, <b>Room Type</b>, <b>Room</b> and
     * <b>Bed Class</b> (all required). {@code attempt} shifts the code/number so a retry after "already
     * exists" submits genuinely different details.
     */
    public String fillBedDetails(int attempt) {
        problems.clear();
        String code = "BD" + String.format("%06d", Math.abs((System.nanoTime() + attempt * 7919L) % 1000000));
        String number = "AT" + String.format("%04d", Math.abs((System.nanoTime() + attempt * 104729L) % 10000));
        lastCode = code;
        lastBedNumber = number;
        boolean okCode = type("bd-code", code, "Code");
        boolean okNo = type("bd-no", number, "Bed Number");
        String ward = pickDropdown(DD_WARD, null, "Ward");
        String roomType = pickDropdown(DD_ROOM_TYPE, null, "Room Type");
        String room = pickDropdown(DD_ROOM, null, "Room");
        String bedClass = pickDropdown(DD_BED_CLASS, null, "Bed Class");
        return "Code=" + (okCode ? code : "(failed)") + " | BedNumber=" + (okNo ? number : "(failed)")
                + " | Ward=" + (ward.isEmpty() ? "(none)" : ward) + " | RoomType=" + (roomType.isEmpty() ? "(none)" : roomType)
                + " | Room=" + (room.isEmpty() ? "(none)" : room) + " | BedClass=" + (bedClass.isEmpty() ? "(none)" : bedClass);
    }

    public boolean tickNonCensusCheckbox() {
        Locator cb = page.getByRole(com.microsoft.playwright.options.AriaRole.CHECKBOX,
                new Page.GetByRoleOptions().setName("Non-Census (Lodger)")).first();
        try {
            if (cb.count() == 0) { problems.add("the Non-Census checkbox was not found"); return false; }
            cb.click(new Locator.ClickOptions().setForce(true).setTimeout(5000));
        } catch (Exception e) { problems.add("the Non-Census checkbox could not be ticked"); return false; }
        page.waitForTimeout(300);
        return Boolean.TRUE.equals(cb.isChecked());
    }

    /** Tick the first available Amenity checkbox (after "Select all amenities"). Returns its name, or "" if none. */
    public String selectAmenity() {
        Locator boxes = page.locator("main input[type=checkbox]");
        int count = boxes.count();
        for (int i = 0; i < count; i++) {
            Locator b = boxes.nth(i);
            String label = b.getAttribute("aria-label");
            if (label == null || label.equalsIgnoreCase("Select all amenities") || label.toLowerCase().contains("non-census")) continue;
            try { b.click(new Locator.ClickOptions().setForce(true).setTimeout(5000)); }
            catch (Exception e) { continue; }
            page.waitForTimeout(300);
            if (Boolean.TRUE.equals(b.isChecked())) return label;
        }
        problems.add("no amenity checkbox could be ticked");
        return "";
    }

    // ---- submit ------------------------------------------------------------------------------------------------

    public String submitAndGetToast() {
        lastToast = "";
        try {
            page.locator("button[type=submit]:has-text('Save')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Save button could not be clicked"); return ""; }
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
