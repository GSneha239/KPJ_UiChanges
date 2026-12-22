package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Sub Group</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: in this UI the screen is titled "SubGroup" and reached via the sidebar's own "Search
 * menu" box for "SubGroup" ({@code /billing/sub-groups}). The Add form
 * ({@code /billing/sub-groups/new}, header "Add sub group") has {@code #sg-code} (Sub Group Code*),
 * {@code #sg-name} (Sub Group*), a Doctor Share Applicable checkbox, and a mandatory Sub group Details row
 * selection — plus TWO REQUIRED PrimeNG {@code p-select} dropdowns, Location ({@code #sg-loc}) and Group
 * ({@code #sg-grp}).</p>
 *
 * <p><b>Known app defect, not script-fixable</b>: both Location and Group are rendered permanently disabled
 * ({@code class="p-disabled"}) on the Add form, confirmed live on a completely fresh login (full logout +
 * re-login, not just a stale page state). A new Sub Group cannot be created via this UI at all right now —
 * the same class of defect as {@link Payor} and {@link com.kpj.pages.ApplicationConfiguration_page.Billing_page.Group}.</p>
 */
public class SubGroupMaster extends BasePage {

    public SubGroupMaster(Page page) { super(page); }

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/sub-groups']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("SubGroup");
        if (href.isEmpty()) { problems.add("menu search for \"SubGroup\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the SubGroup menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/sub-groups/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/billing/sub-groups/new"); }

    public String currentScreen() { return page.url(); }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("a:has-text('Add'), button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Add sub group form did not open (" + page.url() + ")");
        return ok();
    }

    /** True when the two required dropdowns (Location, Group) are disabled — the known app defect. */
    public boolean locationAndGroupAreDisabled() {
        Object r = page.evaluate("() => {" + JS + " const loc=document.getElementById('sg-loc'), grp=document.getElementById('sg-grp');"
                + " const dis=el=>{ if(!el) return false; const w=el.closest('.p-select'); return !!w && w.classList.contains('p-disabled'); };"
                + " return dis(loc) && dis(grp); }");
        return Boolean.TRUE.equals(r);
    }
}
