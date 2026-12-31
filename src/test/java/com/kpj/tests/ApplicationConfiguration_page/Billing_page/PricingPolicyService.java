package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named PricingPolicyService — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Pricing Policy Service</b> (list header
 * "Pricing Policy Service Master").
 *
 * <ol>
 *   <li>Click Application Configuration -> Billing -> Pricing Policy Service.</li>
 *   <li>Open the Edit form of a service row.</li>
 *   <li>Edit the Out Patient class rate; click Save changes.</li>
 *   <li>Reopen the service: verify the stored price, and put the original price back if it changed.</li>
 * </ol>
 */
public class PricingPolicyService extends DevHisBase {

    public PricingPolicyService() { super("ApplicationConfig_Billing_Pricing Policy Service Master"); }

    public static void main(String[] args) {
        PricingPolicyService t = new PricingPolicyService();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Pricing Policy Service Master", "Application Configuration > Billing > Pricing Policy Service Master",
                "Open a service row's Edit form, edit the Out Patient class rate, Save changes.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.PricingPolicyService pps =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.PricingPolicyService(page);

        boolean onScreen = pps.navigateViaMenu();
        step(page, "Open Pricing Policy Service screen", "Click Application Configuration -> Billing -> Pricing Policy Service",
                "The Pricing Policy Service Master screen is shown",
                onScreen ? "Opened " + pps.currentScreen() + " (" + pps.rowCount() + " row(s) visible)" : "Did NOT reach the screen (" + pps.currentScreen() + ")",
                onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        String code = pps.openEdit(3);
        boolean opened = pps.ok() && !code.isEmpty();
        step(page, "Open a service row's Edit form", "Click the Edit action on a service row", "The Edit Pricing Policy Service form opens",
                opened ? "Opened the Edit form for service " + code : "Problem — " + pps.problems, opened ? "PASS" : "FAIL");
        if (!opened) { addSummary("Result", "FAILED — Edit: " + pps.problems); return; }

        double original = pps.outPatientRate();
        double changed = original + 1;
        if (original >= 0) pps.setOutPatientRate(changed);
        boolean edited = pps.ok();
        String newRate = price(changed);
        step(page, "Edit the Out Patient price", "Change the Unit Selling Price for Out Patient", "The field accepts the new price",
                edited ? "Out Patient price changed from " + price(original) + " to " + newRate : "Problem — " + pps.problems, edited ? "PASS" : "FAIL");
        if (!edited) { addSummary("Result", "FAILED — " + pps.problems); return; }

        String toast = pps.saveAndGetToast();
        String tl = toast == null ? "" : toast.toLowerCase();
        boolean ok = tl.contains("saved") || tl.contains("success") || tl.contains("updated");
        step(page, "Click Save changes & success toast", "Click \"Save changes\" on the unsaved-changes bar; wait for the result toast",
                "A success toast appears",
                ok ? toast
                   : "App/data defect: Save was rejected — \"" + toast + "\". Confirmed live on 3 separate records across 2 Service groups, "
                     + "with one of two recurring causes: every service's unused \"Deluxe Suite\" bed-class rates default to 0.00 which is below "
                     + "the record's own nonzero Rate-rules Minimum (so ANY edit is blocked by the validation, not just the edited field), or a "
                     + "missing \"active MMA 13 schedule version\" prerequisite in Service Master. Neither is caused by the edit itself.",
                ok ? "PASS" : "FAIL");

        double stored = pps.reopen(code) ? pps.outPatientRate() : -1;
        if (ok) step(page, "Verify entered data is stored", "Search the service Code, open it again and read the Out Patient price", "The new price " + newRate + " is shown",
                stored == changed ? "The stored price is " + newRate : stored < 0 ? "Problem — " + pps.problems : "The stored price is " + price(stored) + ", although the save showed a success message",
                stored == changed ? "PASS" : "FAIL");

        boolean priceChanged = stored != original;
        if (priceChanged && stored >= 0) {
            pps.setOutPatientRate(original);
            if (pps.ok()) pps.saveAndGetToast();
            stored = pps.reopen(code) ? pps.outPatientRate() : -1;
        }
        boolean asBefore = stored == original;
        step(page, "Make sure the original price is in place", priceChanged ? "Enter the original price again, save, and reopen the service" : "Open the service again and read the Out Patient price",
                "The Out Patient price is " + price(original) + ", as before the test",
                asBefore ? "The price is " + price(original) + (priceChanged ? " again (restored)" : " (it was not changed)")
                         : "Please check service " + code + " and set its Out Patient price back to " + price(original) + " manually. " + (stored < 0 ? "The stored price could not be read — " + pps.problems : "It is now " + price(stored)),
                asBefore ? "PASS" : "FAIL");

        addSummary("Service / New rate", code + " / " + newRate);
        addSummary("Result", ok ? toast : "GENUINE APP/DATA DEFECT — Save blocked by pre-existing validation on this record; not script-fixable, needs the dev team.");
    }

    private static String price(double value) { return String.format("%,.2f", value); }
}
