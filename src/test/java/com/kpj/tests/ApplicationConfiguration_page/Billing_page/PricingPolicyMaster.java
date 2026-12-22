package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named PricingPolicyMaster — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Pricing Policy</b> (menu label "Pricing Policy Master";
 * same underlying entity/form as {@link PriceRevisionApplicability}, see its page-object javadoc).
 *
 * <ol>
 *   <li>Click Application Configuration -> Billing -> Pricing Policy; click Add.</li>
 *   <li>Enter Code + Description, tick a Location row; add one Discount/Mark-up Policy detail row; click
 *       Submit -> success toast.</li>
 *   <li>Verify the new row is stored in the list (via its own Code filter).</li>
 * </ol>
 */
public class PricingPolicyMaster extends DevHisBase {

    public PricingPolicyMaster() { super("ApplicationConfig_Billing_PricingPolicyMaster"); }

    public static void main(String[] args) {
        PricingPolicyMaster t = new PricingPolicyMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Pricing Policy", "Application Configuration > Billing > Pricing Policy",
                "Add a Pricing Policy: Add, fill Code/Description, tick a Location row, add a detail row, Submit.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.PricingPolicyMaster pp =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.PricingPolicyMaster(page);

        boolean onScreen = pp.navigateViaMenu();
        step(page, "Open Pricing Policy screen", "Click Application Configuration -> Billing -> Pricing Policy",
                "The Pricing Policy Master screen is shown",
                onScreen ? "Opened " + pp.currentScreen() : "Did NOT reach the screen (" + pp.currentScreen() + ")", onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean added = pp.clickAdd();
        step(page, "Click Add", "Click Add", "The Add pricing policy form opens",
                added ? "Add form opened (" + pp.currentScreen() + ")" : "Problem — " + pp.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + pp.problems); return; }

        String fill = pp.fillDetails(0);
        boolean fillOk = pp.ok() && !fill.isEmpty();
        step(page, "Fill the details", "Enter Code + Description and tick a Location row", "All required fields are filled",
                fillOk ? fill : "Problem — " + pp.problems, fillOk ? "PASS" : "FAIL");
        if (!fillOk) { addSummary("Result", "FAILED — " + pp.problems); return; }

        String detail = pp.addDiscountMarkupRow();
        boolean detailOk = pp.ok() && !detail.isEmpty();
        step(page, "Add a Discount/Mark-up Policy detail row",
                "Fill Group, Type, Markup%, Hospital Rate; click the form's own Add",
                "The detail row is appended — required for the save to actually persist",
                detailOk ? detail : "Problem — " + pp.problems, detailOk ? "PASS" : "FAIL");
        if (!detailOk) { addSummary("Result", "FAILED — " + pp.problems); return; }

        String toast = pp.submitAndGetToast();
        String tl = toast == null ? "" : toast.toLowerCase();
        boolean ok = tl.contains("saved") || tl.contains("success") || tl.contains("added") || tl.contains("updated");
        step(page, "Verify success toast message", "Click Submit; wait for the success toast", "'Tariff Details Saved Successfully' toast",
                toast == null || toast.isEmpty() ? "No toast appeared" : toast, ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String r : pp.searchByCode(pp.lastCode))
                    if (r.toLowerCase().contains(pp.lastCode.toLowerCase()) && r.toLowerCase().contains(pp.lastName.toLowerCase())) listed = r;
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code Filter Input", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Code / Description", pp.lastCode + " / " + pp.lastName);
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
