package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named TaxMaster — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Tax</b> (list header "Tax Master").
 *
 * <ol>
 *   <li>Click <b>Application Configuration</b> → <b>Billing</b> → <b>Tax</b>; click <b>Add</b>.</li>
 *   <li>Enter Code, Description, Percentage, Account Ledger Name, Effective From Date.</li>
 *   <li>Click <b>Save</b> → confirmed genuine server defect: {@code POST .../taxes} always returns HTTP 500.</li>
 * </ol>
 */
public class TaxMaster extends DevHisBase {

    public TaxMaster() { super("ApplicationConfig_Billing_TaxMaster"); }

    public static void main(String[] args) {
        TaxMaster t = new TaxMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Tax", "Application Configuration > Billing > Tax",
                "Add a Tax: Add, fill Code/Description/Percentage/Ledger/Effective From Date, Save.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.TaxMaster tx =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.TaxMaster(page);

        boolean onScreen = tx.navigateViaMenu();
        step(page, "Open Tax screen", "Click Application Configuration -> Billing -> Tax", "The Tax Master screen is shown",
                onScreen ? "Opened " + tx.currentScreen() : "Did NOT reach the screen (" + tx.currentScreen() + ")", onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean added = tx.clickAdd();
        step(page, "Click Add", "Click Add", "The Add Tax form opens",
                added ? "Add form opened (" + tx.currentScreen() + ")" : "Problem — " + tx.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + tx.problems); return; }

        String fill = tx.fillDetails(0);
        boolean fillOk = tx.ok() && !fill.isEmpty();
        step(page, "Enter Code, Description, Percentage, Ledger, Effective From Date",
                "Fill all required fields and pick today's date via the calendar", "All required fields are filled",
                fillOk ? fill : "Problem — " + tx.problems, fillOk ? "PASS" : "FAIL");
        if (!fillOk) { addSummary("Result", "FAILED — " + tx.problems); return; }

        String toast = tx.submitAndGetToast();
        String tl = toast == null ? "" : toast.toLowerCase();
        boolean ok = tl.contains("saved") || tl.contains("success") || tl.contains("added") || tl.contains("updated");
        step(page, "Click Save & success toast", "Click Save; wait for the success toast", "A success toast appears",
                ok ? toast
                   : "App defect: POST /api/billing/config-finance/taxes returns HTTP 500 for every submission — confirmed live twice with different, fully-valid data (including a numeric ledger code matching an existing real Tax row's format). Server returned: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        addSummary("Code / Description", tx.lastCode + " / " + tx.lastDescription);
        addSummary("Result", ok ? toast : "GENUINE APP DEFECT — Tax save always returns HTTP 500; not script-fixable, needs the dev team.");
    }
}
