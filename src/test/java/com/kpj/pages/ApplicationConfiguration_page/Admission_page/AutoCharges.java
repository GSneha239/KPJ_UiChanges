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
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/ipd/masters/auto-charges/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/ipd/masters/auto-charges/new"); }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Auto Charges form did not open (" + page.url() + ")");
        return ok();
    }

    // ---- Services dropdown (~7,900 options; some are non-selectable group headers) ----------------------------

    /** Open the Services dropdown and pick a real (non-header) option at random. Returns its text, or "". */
    public String selectRandomService() {
        problems.clear();
        Locator trigger = page.locator("main .p-select-dropdown").nth(1);
        try { trigger.click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception e) { problems.add("the Services dropdown could not be opened"); return ""; }
        Locator options = page.locator("li[role=option]");
        int count = 0;
        for (int i = 0; i < 30 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
        if (count == 0) { problems.add("no Service options were available"); return ""; }
        Random rnd = new Random();
        for (int attempt = 0; attempt < 20; attempt++) {
            int idx = rnd.nextInt(count);
            Locator opt = options.nth(idx);
            String text = opt.textContent();
            if (text == null) continue;
            String t = text.trim();
            // group headers look like "-- Biochemistry --" or "- Haematology -"
            if (t.matches("^-+.*-+$")) continue;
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
