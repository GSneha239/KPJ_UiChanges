package com.kpj.pages.ApplicationConfiguration_page.Admission_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Admission &gt; <b>Room Type</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: the screen is reached via the sidebar's own "Search menu" box (typing "Room Type"
 * surfaces a direct link, {@code /ipd/masters/room-type}) rather than by expanding menu groups one at a
 * time as the old AngularJS build did. The list is a plain HTML table ({@code table.tbl}) with Code, Room
 * Type and Status columns; its "Rows per page" selector is set to 100 so every row is read from one page
 * rather than walking pagination. The Add form ({@code /ipd/masters/room-type/new}) has two real inputs:
 * <b>Code</b> ({@code #adm-code}, digits only - {@code inputMode="numeric"}) and <b>Room Type</b>
 * ({@code #adm-roomtype}, free text), with a real {@code button[type=submit]} labelled Submit. A
 * successful save shows a {@code div.success.toast} ("Room Type details added successfully") and returns
 * to the list.</p>
 */
public class RoomType extends BasePage {

    public RoomType(Page page) { super(page); }

    /** What the last step could not verify (empty = everything held). */
    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastRoomType = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    /** Realistic room-type names to choose from (never "Auto…" junk: the master keeps whatever is saved). */
    private static final String[] NAMES = {
            "Executive Twin Room", "Family Suite", "Deluxe Twin Room", "Garden View Room", "Bariatric Room",
            "Observation Room", "Recovery Suite", "Premier Twin Room", "Twin Sharing Room", "Companion Suite"
    };

    // ---- navigation ------------------------------------------------------------------------------------------

    /** Open the sidebar's menu search box, type {@code query}, and return the FIRST matching link's href (lower-cased), or "" if none appeared. */
    private String searchMenuFor(String query) {
        Locator search = page.locator("input[aria-label='Search menu'], input[placeholder='Search menu']");
        // Confirmed live: on a WIDE/maximized window (this suite's real run mode) the sidebar - including its
        // own Search menu box - is permanently visible, with no toggle needed; clicking the hamburger there
        // instead CLOSES it. Only toggle when the search box is not already on screen (a genuinely narrow
        // viewport, where the sidebar starts collapsed).
        boolean searchVisible = Boolean.TRUE.equals(page.evaluate("() => {" + JS
                + " const e=[...document.querySelectorAll(\"input[aria-label='Search menu'], input[placeholder='Search menu']\")][0]; return !!e && vis(e); }"));
        if (!searchVisible) {
            try {
                Locator toggle = page.locator("button[aria-label='Toggle menu']");
                if (toggle.count() > 0) toggle.first().click(new Locator.ClickOptions().setTimeout(5000));
            } catch (Exception ignore) { /* menu may already be open */ }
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

    /** Navigate to Room Type via the sidebar's menu search. Clicks the found link and waits for the list. */
    public boolean navigateViaMenu() {
        String href = searchMenuFor("Room Type");
        if (href.isEmpty()) { problems.add("menu search for \"Room Type\" found no link"); return onList(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Room Type menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onList(); i++) page.waitForTimeout(250);
        if (onList()) setRowsPerPageMax();
        return onList();
    }

    public boolean onList() { return page.url().toLowerCase().matches(".*/ipd/masters/room-type/?(\\?.*)?$"); }

    public boolean onForm() {
        return page.url().toLowerCase().contains("/ipd/masters/room-type/new")
                && page.locator("#adm-code").count() > 0;
    }

    /** Widen "Rows per page" to its largest option so every row is on one page. */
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

    /** Every Room Type the list holds (all rows, "Rows per page" already widened), as {code, room type, status}. */
    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('table.tbl tbody tr')];"
                + " return rows.map(tr => { const tds=[...tr.querySelectorAll('td')].map(td=>norm(td.textContent)); return [tds[1]||'', tds[2]||'', tds[3]||'']; }); }");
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

    /** Wait (up to 20 s) for the list's table to hold rows; returns them. */
    public List<String[]> awaitExisting() {
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < 80 && rows.isEmpty(); i++) { rows = existing(); if (rows.isEmpty()) page.waitForTimeout(250); }
        return rows;
    }

    /** The pager text ("1–25 of 60"), "" when there is none. */
    public String pagerText() {
        Object r = page.evaluate("() => { const m=(document.body.innerText||'').match(/\\d+\\s*[-\u2013]\\s*\\d+\\s*of\\s*\\d+/i); return m? m[0].replace(/\\s+/g,' ') : ''; }");
        return r == null ? "" : r.toString();
    }

    private static boolean taken(List<String[]> rows, String code, String name) {
        for (String[] r : rows) {
            if (!code.isEmpty() && r[0].trim().equalsIgnoreCase(code.trim())) return true;
            if (!name.isEmpty() && r[1].trim().equalsIgnoreCase(name.trim())) return true;
        }
        return false;
    }

    /**
     * Choose a Code and a Room Type that neither collide with an existing row nor with each other's
     * pattern, ignoring case. The Code field is digits-only ({@code inputMode="numeric"}) on this build, so
     * unlike the old app's letters-plus-digits scheme, the code is purely numeric - the timestamp's own
     * last 2-4 digits, stepped until unused.
     */
    public String[] pickNew(List<String[]> rows, int skip) {
        String name = "";
        int seen = 0;
        for (int round = 0; round < 50 && name.isEmpty(); round++) {
            for (String base : NAMES) {
                String cand = round == 0 ? base : base + " " + (round + 1);
                if (taken(rows, "", cand)) continue;
                if (seen++ < skip) continue;
                name = cand;
                break;
            }
        }
        String code = "";
        long ts = System.currentTimeMillis() % 10000;
        for (int n = 0; n < 50 && code.isEmpty(); n++) {
            String cand = String.valueOf((ts + n) % 10000);
            if (!taken(rows, cand, "")) code = cand;
        }
        lastRoomType = name;
        lastCode = code;
        return new String[]{code, name};
    }

    // ---- add form ----------------------------------------------------------------------------------------------

    /** Click Add on the list and wait for the form. */
    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Room Type form did not open (" + page.url() + ")");
        return ok();
    }

    private boolean type(String id, String value, String what) {
        Locator in = page.locator("#" + id);
        try {
            in.scrollIntoViewIfNeeded();
            in.click(new Locator.ClickOptions().setTimeout(5000));
            in.fill("", new Locator.FillOptions().setTimeout(5000));
            in.pressSequentially(value, new Locator.PressSequentiallyOptions().setDelay(40));
        } catch (Exception e) { problems.add("the " + what + " could not be typed"); return false; }
        page.waitForTimeout(300);
        String box = String.valueOf(page.evaluate("(i) => { const e=document.getElementById(i); return e? e.value : ''; }", id)).trim();
        if (!value.equals(box)) problems.add("the " + what + " box shows \"" + box + "\" instead of \"" + value + "\"");
        return ok();
    }

    public boolean enterCode(String code) { problems.clear(); return type("adm-code", code, "Code"); }

    public boolean enterRoomType(String name) { problems.clear(); return type("adm-roomtype", name, "Room Type"); }

    // ---- submit ------------------------------------------------------------------------------------------------

    /** Click Submit and wait for the toast. Returns the toast text ("" if none appeared). */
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

    /** The screen refused because the code or room type already exists. */
    public boolean rejectedAsDuplicate() {
        String t = lastToast.toLowerCase();
        return t.contains("already") || t.contains("exist") || t.contains("duplicate");
    }

    /** The toast is a success message. */
    public boolean saveSucceeded() {
        String t = lastToast.toLowerCase();
        return (t.contains("success") || t.contains("added")) && !rejectedAsDuplicate();
    }
}
