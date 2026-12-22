package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Paymode Master</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box for "Paymode"
 * ({@code /billing/paymodes}). This screen is READ-ONLY — a Location {@code p-select} + Search button and a
 * list of 65 pay modes (Paymode Id, Code, Paymode Type, Ledger Name, GL Code); there is no Add/Edit/Submit
 * anywhere on it. Verification here is functional (does the Location search and the list's own global
 * filter, {@code input[aria-label='Filter pay modes']}, actually narrow the results), not a "data is stored"
 * check — there is nothing to save on this screen.</p>
 */
public class PaymodeMaster extends BasePage {

    public PaymodeMaster(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/paymodes']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Paymode");
        if (href.isEmpty()) { problems.add("menu search for \"Paymode\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Paymode Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/paymodes/?(\\?.*)?$"); }

    public String currentScreen() { return page.url(); }

    // ---- read-only list ------------------------------------------------------------------------------------

    public List<String> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row, table tbody tr')].filter(vis);"
                + " return rows.map(row => norm(row.textContent)); }");
        List<String> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) out.add(String.valueOf(row));
        return out;
    }

    public boolean clickSearch() {
        try {
            page.locator("button:has-text('Search')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Search button could not be clicked"); return false; }
        page.waitForTimeout(1500);
        return true;
    }

    /** Types {@code text} into the list's own global filter box and returns the matching rows' text. */
    public List<String> filter(String text) {
        try {
            Locator filterBox = page.locator("input[aria-label='Filter pay modes']");
            filterBox.first().click(new Locator.ClickOptions().setTimeout(5000));
            filterBox.first().fill(text, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1200);
        return existing();
    }
}
