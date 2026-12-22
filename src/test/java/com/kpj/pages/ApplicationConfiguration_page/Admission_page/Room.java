package com.kpj.pages.ApplicationConfiguration_page.Admission_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Admission &gt; <b>Room</b> ("Room Master") — Page Object, rewritten
 * against the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box searching for "Room Master"
 * ({@code /ipd/masters/room}). The Add form ({@code /ipd/masters/room/new}) has <b>Code</b> ({@code #rm-code})
 * and <b>Remark</b> ({@code #rm-desc}) text fields, ONE PrimeNG {@code p-select} dropdown (<b>Room Type*</b>),
 * an Amenities checklist (same catalogue as the "Room Amenities" common master — checkboxes with only an
 * {@code aria-label}, no id — confirmed required: submitting with none ticked gives the toast "Select at
 * least One Amenity"), and an optional Room Photo file upload. Save is {@code button[type=submit]}, confirmed
 * live with a real save (toast "Room saved successfully", back on the list afterwards).</p>
 */
public class Room extends BasePage {

    public Room(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastRemark = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    /** Realistic room-name/description values; a retry after "already exists" must still read like real data. */
    private static final String[] REMARKS = {
            "Deluxe Room", "Standard Room", "Suite Room", "Family Room",
            "Executive Room", "Twin Sharing Room", "Single Occupancy Room", "Premium Room"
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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/ipd/masters/room']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Room Master");
        if (href.isEmpty()) { problems.add("menu search for \"Room Master\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Room Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        if (onScreen()) setRowsPerPageMax();
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/ipd/masters/room/?(\\?.*)?$"); }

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

    public boolean onForm() { return page.url().toLowerCase().contains("/ipd/masters/room/new") && page.locator("#rm-code").count() > 0; }

    public String currentScreen() { return page.url(); }

    // ---- the list -----------------------------------------------------------------------------------------------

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

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Room Master form did not open (" + page.url() + ")");
        return ok();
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
     * Fill a unique <b>Code</b> + <b>Remark</b>. {@code attempt} shifts the code and remark so a retry after
     * "already exists" submits genuinely different details.
     */
    public String fillCodeAndRemark(int attempt) {
        problems.clear();
        String code = "RM" + String.format("%06d", Math.abs((System.nanoTime() + attempt * 7919L) % 1000000));
        String remark = REMARKS[attempt % REMARKS.length] + " " + code.substring(code.length() - 4);
        lastCode = code;
        lastRemark = remark;
        boolean okCode = type("rm-code", code, "Code");
        boolean okRemark = type("rm-desc", remark, "Remark");
        return "Code=" + (okCode ? code : "(failed)") + " | Remark=" + (okRemark ? remark : "(failed)");
    }

    /** Open the Room Type dropdown and pick its first option. Returns the chosen text, or "" on failure. */
    public String selectRoomType() {
        Locator trigger = page.locator("main .p-select-dropdown").first();
        try { trigger.click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception e) { problems.add("the Room Type dropdown could not be opened"); return ""; }
        Locator options = page.locator("li[role=option]");
        int count = 0;
        for (int i = 0; i < 30 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
        if (count == 0) { problems.add("no Room Type options were available"); return ""; }
        Locator chosen = options.first();
        String text = chosen.textContent();
        try { chosen.click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception e) { problems.add("the Room Type option could not be clicked"); return ""; }
        page.waitForTimeout(300);
        return text == null ? "" : text.trim();
    }

    /** Tick the first available Amenity checkbox (after "Select all amenities"; at least one is required to save). Returns its name, or "" if none. */
    public String selectAmenity() {
        Locator boxes = page.locator("main input[type=checkbox]");
        int count = boxes.count();
        for (int i = 0; i < count; i++) {
            Locator b = boxes.nth(i);
            String label = b.getAttribute("aria-label");
            if (label == null || label.equalsIgnoreCase("Select all amenities")) continue;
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
        return (t.contains("success") || t.contains("saved") || t.contains("added")) && !rejectedAsDuplicate();
    }
}
