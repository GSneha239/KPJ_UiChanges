package com.kpj.pages.ApplicationConfiguration_page.Admission_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Application Configuration &gt; Admission &gt; <b>Auto Charges</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box ({@code /ipd/masters/auto-charges}).
 * That list/settings page itself has an <b>Add</b> button leading to {@code /ipd/masters/auto-charges/new}:
 * a <b>Location</b> (pre-filled PrimeNG {@code p-select}) and a <b>Services</b> {@code p-select} holding
 * ~7,900 options (confirmed live — some are non-selectable group headers starting with "--" or "-"). Picking
 * a service and clicking the form's own (inner) <b>Add</b> button appends it to a <b>SERVICES</b> list shown
 * on the same page; <b>Minimum Hours to Qualify for Half Day</b> already carries a default value. Submitting
 * shows the toast "Auto Charges saved successfully" (confirmed with a real save, service AB002).</p>
 */
public class AutoCharges extends BasePage {

    public AutoCharges(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href*='auto-charges']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Auto Charges");
        if (href.isEmpty()) { problems.add("menu search for \"Auto Charges\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Auto Charges menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        if (onScreen()) setRowsPerPageMax();
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/ipd/masters/auto-charges/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/ipd/masters/auto-charges/new"); }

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

    /** Every configured charge's Service text (e.g. "AB002 - Oesophagogastrectomy"), as shown on the list. */
    public List<String> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('table.tbl tbody tr')];"
                + " return rows.map(tr => { const tds=[...tr.querySelectorAll('td')].map(td=>norm(td.textContent)); return tds[0]||''; }); }");
        List<String> out = new ArrayList<>();
        if (r instanceof List) for (Object s : (List<?>) r) out.add(String.valueOf(s));
        return out;
    }

    /** Types {@code text} into the list's own "Filter Services" column-filter box (confirmed live:
     *  {@code input[aria-label='Filter Services']} — this screen has no separate Code column) and returns the
     *  matching rows — more reliable than scanning every page for a just-saved row. */
    public List<String> searchByService(String text) {
        try {
            Locator filter = page.locator("input[aria-label='Filter Services']");
            filter.first().click(new Locator.ClickOptions().setTimeout(5000));
            filter.first().fill(text, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1000);
        return existing();
    }

    /** The URL alone can match before the Location/Services p-select components finish mounting. */
    private boolean formReady() {
        if (!onForm()) return false;
        Object r = page.evaluate("() => document.querySelectorAll('main .p-select-dropdown').length");
        return r instanceof Number && ((Number) r).intValue() >= 2;
    }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) { problems.add("the Auto Charges form did not open (" + page.url() + ")"); return false; }
        // Give the Location/Services p-select components time to mount before any caller tries to click them.
        for (int i = 0; i < 40 && !formReady(); i++) page.waitForTimeout(250);
        if (!formReady()) problems.add("the form opened but its Location/Services fields never rendered");
        return ok();
    }

    // ---- Services dropdown (~7,900 options; some are non-selectable group headers) ----------------------------

    /** Open the Services dropdown and pick a real (non-header) option at random. Returns its text, or "". */
    public String selectRandomService() {
        problems.clear();
        Locator trigger = page.locator("main .p-select-dropdown").nth(1);
        boolean opened = false;
        for (int attempt = 0; attempt < 3 && !opened; attempt++) {
            try { trigger.click(new Locator.ClickOptions().setTimeout(8000)); opened = true; }
            catch (Exception e) { page.waitForTimeout(500); }
        }
        if (!opened) { problems.add("the Services dropdown could not be opened"); return ""; }
        Locator options = page.locator("li[role=option]");
        int count = 0;
        // The real ~7,900-option list loads asynchronously; before it arrives the dropdown briefly
        // shows a single transient "No results found" placeholder (also a li[role=option]). Waiting only
        // for count > 0 can catch that placeholder and mistake it for a real, selectable service, so keep
        // waiting until the list is actually populated (more than a couple of placeholder-sized entries).
        for (int i = 0; i < 30 && count <= 2; i++) { count = options.count(); if (count <= 2) page.waitForTimeout(300); }
        if (count == 0) { problems.add("no Service options were available"); return ""; }
        Random rnd = new Random();
        for (int attempt = 0; attempt < 20; attempt++) {
            int idx = rnd.nextInt(count);
            Locator opt = options.nth(idx);
            String text = opt.textContent();
            if (text == null) continue;
            String t = text.trim();
            // group headers look like "-- Biochemistry --" or "- Haematology -"; and the transient
            // "No results found" placeholder must never be treated as a real, selectable service.
            if (t.matches("^-+.*-+$") || t.equalsIgnoreCase("No results found")) continue;
            try { opt.click(new Locator.ClickOptions().setTimeout(5000)); }
            catch (Exception e) { continue; }
            page.waitForTimeout(300);
            return t;
        }
        problems.add("no real (non-header) Service option could be picked after 20 tries");
        return "";
    }

    public String clickInnerAdd() {
        try {
            page.locator("main button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the inner Add button could not be clicked"); return ""; }
        page.waitForTimeout(400);
        Object r = page.evaluate("() => {" + JS + " const h=[...document.querySelectorAll('h2,h3,legend')].find(e=>/services/i.test(norm(e.textContent)));"
                + " const container = h ? h.closest('div,section') : document.querySelector('main'); return container ? norm(container.innerText).slice(0,500) : ''; }");
        return r == null ? "" : r.toString();
    }

    public boolean serviceAdded(String service) {
        Object r = page.evaluate("() => {" + JS + " return norm(document.querySelector('main').innerText); }");
        return r != null && r.toString().contains(service);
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
}
