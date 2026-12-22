package com.kpj.pages.ApplicationConfiguration_page.Admission_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Admission &gt; <b>Room Amenities</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box searching for "Room Amenities"
 * ({@code /masters/common/room-amenities}). This is the shared, generic "common master" component (the
 * same {@code #cm-code}/{@code #cm-desc} ids used by Floor/MLC Check List): the Code+Description form is
 * shown directly on the list page — there is no separate Add/"new" route to navigate to and no record to
 * tick first; filling the two fields and clicking Submit is the whole flow. The existing rows use an
 * {@code RA} + 5-digit code (RA00001, RA00002, ...) with real amenity names/descriptions.</p>
 */
public class RoomAmenities extends BasePage {

    public RoomAmenities(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastDescription = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    private static final String[] DESCRIPTIONS = {
            "Air Conditioning", "Television", "Mini Refrigerator", "Private Bathroom", "Sofa Bed",
            "Wardrobe", "Reading Lamp", "Telephone Line", "Wi-Fi Access", "Electric Kettle"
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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href*='/masters/common/room-amenities']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Room Amenities");
        if (href.isEmpty()) { problems.add("menu search for \"Room Amenities\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Room Amenities menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        if (onScreen()) setRowsPerPageMax();
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().contains("/masters/common/room-amenities") && page.locator("#cm-code").count() > 0; }

    public String currentScreen() { return page.url(); }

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

    // ---- fill + submit -----------------------------------------------------------------------------------------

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

    /**
     * Fill a unique Code + Description, retrying against {@code attempt} so a retry after "already exists"
     * differs. The Code uses {@code RA} + a 5-digit number one above the largest in use (falling back to
     * {@code RA00001} with nothing to copy).
     */
    public String fillCodeAndDescription(List<String[]> rows, int attempt) {
        problems.clear();
        String desc = "";
        int seen = 0;
        for (int round = 0; round < 50 && desc.isEmpty(); round++) {
            for (String base : DESCRIPTIONS) {
                String cand = round == 0 ? base : base + " (" + (round + 1) + ")";
                if (taken(rows, "", cand)) continue;
                if (seen++ < attempt) continue;
                desc = cand;
                break;
            }
        }
        // The list is paginated (far more rows exist than the one page `rows` holds), so a code derived only
        // from the visible rows' highest number can still collide with a used code on another page. Starting
        // well past the visible maximum, with a wide per-attempt jump, keeps retries from repeating a
        // collision instead of just varying the description against the same already-taken code.
        int maxNo = 0;
        for (String[] r : rows) {
            String c = r[0].trim();
            if (c.length() == 7 && c.startsWith("RA") && c.substring(2).matches("\\d{5}")) maxNo = Math.max(maxNo, Integer.parseInt(c.substring(2)));
        }
        long base = maxNo + 1000 + (System.currentTimeMillis() % 50000) + attempt * 777L;
        String code = "";
        for (int n = 0; n < 200 && code.isEmpty(); n++) {
            String cand = "RA" + String.format("%05d", (base + n) % 100000);
            if (taken(rows, cand, "")) continue;
            code = cand;
        }
        lastCode = code;
        lastDescription = desc;
        boolean okCode = type("cm-code", code, "Code");
        boolean okDesc = type("cm-desc", desc, "Description");
        return "Code=" + (okCode ? code : "(failed)") + " | Description=" + (okDesc ? desc : "(failed)");
    }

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
