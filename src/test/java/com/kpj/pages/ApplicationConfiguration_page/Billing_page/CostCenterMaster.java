package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Cost Centre</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: in this UI the screen is titled "Cost Center List" and reached via the sidebar's own
 * "Search menu" box for "Cost Cent" ({@code /billing/cost-centers}). Its Add form
 * ({@code /billing/cost-centers/new}, header "Add cost centre") shows an explicit on-screen notice:
 * <i>"Cost Centre Master is maintained at the SDM site; hospitals cannot add or edit it."</i> — and all
 * three fields (Cost Centre Code*, Cost Centre Name*, Profit Centre*) are confirmed {@code disabled}. This
 * is INTENTIONAL, by-design read-only behavior (the notice says so explicitly), NOT a genuine app defect
 * like {@link SubGroupMaster} or {@link Payor} — so this test verifies the read-only notice and the disabled
 * fields rather than reporting a defect.</p>
 */
public class CostCenterMaster extends BasePage {

    public CostCenterMaster(Page page) { super(page); }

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/cost-centers']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Cost Cent");
        if (href.isEmpty()) { problems.add("menu search for \"Cost Cent\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Cost Centre menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/cost-centers/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/billing/cost-centers/new"); }

    public String currentScreen() { return page.url(); }

    public List<String> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row, table tbody tr')].filter(vis);"
                + " return rows.map(row => norm(row.textContent)); }");
        List<String> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) out.add(String.valueOf(row));
        return out;
    }

    public List<String> searchByCode(String code) {
        try {
            Locator filter = page.locator("input[aria-label='Filter cost centres']");
            filter.first().click(new Locator.ClickOptions().setTimeout(5000));
            filter.first().fill(code, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1200);
        return existing();
    }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("a:has-text('Add'), button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Add Cost Centre form did not open (" + page.url() + ")");
        return ok();
    }

    /** True when the on-screen "maintained at the SDM site" read-only notice is shown. */
    public boolean readOnlyNoticeShown() {
        Object r = page.evaluate("() => {" + JS + " return [...document.querySelectorAll('main *')].filter(vis).some(e => /maintained at the sdm site/i.test(norm(e.textContent||''))); }");
        return Boolean.TRUE.equals(r);
    }

    /** True when Cost Centre Code/Name/Profit Centre are all disabled — the intentional, by-design state. */
    public boolean fieldsAreDisabled() {
        Object r = page.evaluate("() => {" + JS + " const ids=['cc-code','cc-name','cc-profit'];"
                + " return ids.every(id => { const el=document.getElementById(id); return !!el && el.disabled; }); }");
        return Boolean.TRUE.equals(r);
    }
}
