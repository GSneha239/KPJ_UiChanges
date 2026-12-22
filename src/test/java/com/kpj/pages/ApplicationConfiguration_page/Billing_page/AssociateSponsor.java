package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Associate Sponsor</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: in this UI the screen is titled "Associate Receivable" and reached via the sidebar's
 * own "Search menu" box for "Associate" ({@code /billing/associate-receivables}). The Add form
 * ({@code /billing/associate-receivables/new}) has FOUR cascading PrimeNG {@code p-select} dropdowns, in
 * document order: <b>Location</b> (1 option, confirmed live), <b>Pricing Policy</b> (required; ~188
 * options), <b>Payor</b> (required; filtered by Pricing Policy), <b>Associate Sponsor</b> (required;
 * filtered by Payor). A successful save shows the toast "Associate Sponsor Saved Successfully" and returns
 * to the list. The list itself renders as an <b>ag-Grid</b> (not a {@code table.tbl}) with columns Location
 * Name, Sponsor Name (Payor), Associate Sponsor Name, Pricing Policy Name, Status — confirmed live with 4
 * existing rows, no rows-per-page control (ag-Grid shows all rows without an explicit page size).</p>
 */
public class AssociateSponsor extends BasePage {

    public AssociateSponsor(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastLocation = "", lastPricingPolicy = "", lastPayor = "", lastAssociate = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    // dropdown-trigger indices, in the confirmed-live document order
    private static final int DD_LOCATION = 0, DD_PRICING_POLICY = 1, DD_PAYOR = 2, DD_ASSOCIATE = 3;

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/associate-receivables']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Associate");
        if (href.isEmpty()) { problems.add("menu search for \"Associate\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Associate Sponsor menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/associate-receivables/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/billing/associate-receivables/new"); }

    // ---- the list (ag-Grid — no table.tbl here) ------------------------------------------------------------

    /** No rows-per-page control was found on this ag-Grid list; kept as a no-op for parity with other screens. */
    public void setRowsPerPageMax() { }

    /** Every associate sponsor as {payor, associate, pricingPolicy}; columns are Location, Sponsor (Payor),
     *  Associate Sponsor, Pricing Policy, Status. */
    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row')];"
                + " return rows.map(row => { const tds=[...row.querySelectorAll('.ag-cell')].map(td=>norm(td.textContent)); return [tds[1]||'', tds[2]||'', tds[3]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1)), String.valueOf(c.get(2))}); }
        return out;
    }

    /** Types {@code text} into the list's own global filter box (confirmed live:
     *  {@code input[aria-label='Filter associate sponsors']} — this screen has no per-column filter) and
     *  returns the matching rows — more reliable than scanning every page for a just-saved row. */
    public List<String[]> searchByText(String text) {
        try {
            Locator filter = page.locator("input[aria-label='Filter associate sponsors']");
            filter.first().click(new Locator.ClickOptions().setTimeout(5000));
            filter.first().fill(text, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1200);
        return existing();
    }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Associate Sponsor form did not open (" + page.url() + ")");
        return ok();
    }

    // ---- cascading dropdowns --------------------------------------------------------------------------------

    /** Open the {@code index}-th dropdown trigger and click its {@code ordinal}-th option (1-based, wrapping).
     *  Returns the text picked, or "" if the dropdown had no options. */
    private String pickDropdown(int index, int ordinal, String what) {
        Locator trigger = page.locator("main .p-select-dropdown").nth(index);
        try { trigger.click(new Locator.ClickOptions().setTimeout(6000)); }
        catch (Exception e) { problems.add("the " + what + " dropdown could not be opened"); return ""; }
        Locator options = page.locator("li[role=option]");
        int count = 0;
        for (int i = 0; i < 30 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
        if (count == 0) { problems.add("no options were available for " + what); return ""; }
        int idx = ((ordinal - 1) % count + count) % count;
        Locator chosen = options.nth(idx);
        String text = chosen.textContent();
        try { chosen.click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception e) { problems.add("the " + what + " option could not be clicked"); return ""; }
        page.waitForTimeout(400);
        return text == null ? "" : text.trim();
    }

    /** Select Location (always ordinal 1), then Pricing Policy at the given ordinal (1-based — shifts on
     *  retry after "already exists"), then the first Payor and first Associate Sponsor the cascade offers. */
    public String fillCascade(int pricingPolicyOrdinal) {
        problems.clear();
        lastLocation = pickDropdown(DD_LOCATION, 1, "Location");
        lastPricingPolicy = pickDropdown(DD_PRICING_POLICY, pricingPolicyOrdinal, "Pricing Policy");
        lastPayor = lastPricingPolicy.isEmpty() ? "" : pickDropdown(DD_PAYOR, 1, "Payor");
        lastAssociate = lastPayor.isEmpty() ? "" : pickDropdown(DD_ASSOCIATE, 1, "Associate Sponsor");
        return "Location=" + (lastLocation.isEmpty() ? "(none)" : lastLocation)
                + " | PricingPolicy=" + (lastPricingPolicy.isEmpty() ? "(none)" : lastPricingPolicy)
                + " | Payor=" + (lastPayor.isEmpty() ? "(none)" : lastPayor)
                + " | AssociateSponsor=" + (lastAssociate.isEmpty() ? "(none)" : lastAssociate);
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
