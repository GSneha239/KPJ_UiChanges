package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/**
 * Application Configuration &gt; Billing &gt; <b>Pricing Policy</b> (menu label "Pricing Policy Master").
 *
 * <p>Confirmed live to be the SAME underlying entity and Add form as {@link PriceRevisionApplicability}
 * ("Price Revision/ Applicability" / "Service Applicable List") — both {@code /billing/service-applicable}
 * and {@code /billing/pricing-policies} land on the identical {@code /billing/pricing-policies/new} Add
 * form, and a save from either lands back on {@code /billing/pricing-policies} with the same
 * "Code Filter Input" filter box. This class is a thin variant that reaches the screen via its own menu
 * entry ("Pricing Policy Master" -&gt; {@code /billing/pricing-policies}) instead of "Applicable", and
 * otherwise reuses all of {@link PriceRevisionApplicability}'s form-filling, detail-row-persistence-fix, and
 * filter-search logic unchanged.</p>
 */
public class PricingPolicyMaster extends PriceRevisionApplicability {

    public PricingPolicyMaster(Page page) { super(page); }

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    @Override
    public boolean navigateViaMenu() {
        try { com.kpj.pages.SidebarMenu.expand(page, "Application Configuration", "Billing Configuration"); }
        catch (Exception e) { problems.add("Application Configuration, Billing Configuration could not be opened in the menu"); return onScreen(); }
        try {
            page.locator("nav a[href='/billing/pricing-policies']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Pricing Policy Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    @Override
    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/pricing-policies/?(\\?.*)?$"); }
}
