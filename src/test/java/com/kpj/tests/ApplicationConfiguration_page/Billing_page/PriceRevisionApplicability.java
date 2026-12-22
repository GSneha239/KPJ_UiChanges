package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named PriceRevisionApplicability — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Price Revision/ Applicability</b> (list header "Service
 * Applicable List").
 *
 * <ol>
 *   <li>Click <b>Application Configuration</b> → <b>Billing</b> → <b>Price Revision/ Applicability</b>;
 *       click <b>Add</b>.</li>
 *   <li>Enter Code + Description, tick a Location row; add one Discount/Mark-up Policy detail row — a save
 *       with no detail row shows a success toast but does NOT persist, confirmed live; click <b>Submit</b>
 *       → success toast.</li>
 *   <li>Verify the new row is stored in the list (via its own Code filter).</li>
 * </ol>
 */
public class PriceRevisionApplicability extends DevHisBase {

    public PriceRevisionApplicability() { super("ApplicationConfig_Billing_PriceRevisionApplicability"); }

    public static void main(String[] args) {
        PriceRevisionApplicability t = new PriceRevisionApplicability();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Price Revision/ Applicability", "Application Configuration > Billing > Price Revision/ Applicability",
                "Add a Pricing Policy: Add, fill Code/Description, tick a Location row, Submit.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.PriceRevisionApplicability pr =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.PriceRevisionApplicability(page);

        boolean onScreen = pr.navigateViaMenu();
        step(page, "Open Price Revision/ Applicability screen", "Click Application Configuration -> Billing -> Price Revision/ Applicability",
                "The Service Applicable List screen is shown",
                onScreen ? "Opened " + pr.currentScreen() : "Did NOT reach the screen (" + pr.currentScreen() + ")", onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean added = pr.clickAdd();
        step(page, "Click Add", "Click Add", "The Add pricing policy form opens",
                added ? "Add form opened (" + pr.currentScreen() + ")" : "Problem — " + pr.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + pr.problems); return; }

        String fill = pr.fillDetails(0);
        boolean fillOk = pr.ok() && !fill.isEmpty();
        step(page, "Fill the details", "Enter Code + Description and tick a Location row", "All required fields are filled",
                fillOk ? fill : "Problem — " + pr.problems, fillOk ? "PASS" : "FAIL");
        if (!fillOk) { addSummary("Result", "FAILED — " + pr.problems); return; }

        String detail = pr.addDiscountMarkupRow();
        boolean detailOk = pr.ok() && !detail.isEmpty();
        step(page, "Add a Discount/Mark-up Policy detail row",
                "Fill Tariff/Payor, Group, Type, Markup%, Hospital Rate; click the form's own Add",
                "The detail row is appended — required for the save to actually persist",
                detailOk ? detail : "Problem — " + pr.problems, detailOk ? "PASS" : "FAIL");
        if (!detailOk) { addSummary("Result", "FAILED — " + pr.problems); return; }

        String toast = pr.submitAndGetToast();
        String tl = toast == null ? "" : toast.toLowerCase();
        boolean ok = tl.contains("saved") || tl.contains("success") || tl.contains("added") || tl.contains("updated");
        step(page, "Verify success toast message", "Click Submit; wait for the success toast", "'Tariff Details Saved Successfully' toast",
                toast == null || toast.isEmpty() ? "No toast appeared" : toast, ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String r : pr.searchByCode(pr.lastCode))
                    if (r.toLowerCase().contains(pr.lastCode.toLowerCase()) && r.toLowerCase().contains(pr.lastName.toLowerCase())) listed = r;
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code Filter Input", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Code / Description", pr.lastCode + " / " + pr.lastName);
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
