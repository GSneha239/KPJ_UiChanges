package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named BillStatus — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Bill Status</b>.
 *
 * <ol>
 *   <li>Open the screen; read the existing Code/Description rows.</li>
 *   <li>Select Form Name = "Bill Status"; enter a new, unique <b>Code</b> + <b>Description</b> directly
 *       on the list page (there is no separate Add form on this redesigned screen).</li>
 *   <li>Click <b>Submit</b>; verify the success toast and that the row now appears in the list.</li>
 * </ol>
 *
 * <p>If the server rejects the pair as a duplicate, the next unused description is tried, up to three times.</p>
 *
 * <p>This test SAVES A REAL BILL STATUS into the master on every run.</p>
 */
public class BillStatus extends DevHisBase {

    public BillStatus() { super("ApplicationConfig_Billing_BillStatus"); }

    public static void main(String[] args) {
        BillStatus t = new BillStatus();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Bill Status", "Application Configuration > Billing > Bill Status",
                "Read the existing bill statuses; select Form Name, enter a new, unique Code + Description; Submit; verify the success toast. SAVES A REAL BILL STATUS.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.BillStatus bs =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.BillStatus(page);

        boolean on = bs.navigateViaMenu();
        step(page, "Open Bill Status screen", "Click Application Configuration -> Billing -> Bill Status", "The Bill Status screen is shown",
                on ? "Opened " + bs.currentScreen() : "Did NOT reach the screen (" + bs.currentScreen() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Bill Status not reached"); return; }

        List<String[]> rows = bs.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the bill statuses already in the table", "Read the Bill Status table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " bill status(es) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing bill statuses could not be read"); return; }

        boolean formOk = bs.selectFormName();
        step(page, "Select Form Name", "Open the Form Name dropdown and pick \"Bill Status\"", "\"Bill Status\" is selected",
                formOk ? "Form Name set to Bill Status" : "Problem — " + bs.problems, formOk ? "PASS" : "FAIL");
        if (!formOk) { addSummary("Result", "FAILED — " + bs.problems); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            fill = bs.fillCodeAndDescription(rows, attempt);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    bs.ok() ? fill : "Problem — " + bs.problems, bs.ok() ? "PASS" : "FAIL");
            if (!bs.ok()) { if (attempt != 0) step(page, "Enter Code + Description (retry)", "Enter the Code + Description", "Both fields are accepted", "Problem — " + bs.problems, "FAIL"); addSummary("Result", "FAILED — " + bs.problems); return; }

            toast = bs.submitAndGetToast();
            ok = bs.ok() && bs.saveSucceeded();
            if (!ok && bs.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The bill status is submitted", bs.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + bs.problems,
                bs.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : bs.searchByCode(bs.lastCode)) if (r[0].equalsIgnoreCase(bs.lastCode) && r[1].equalsIgnoreCase(bs.lastDescription)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing bill statuses before", String.valueOf(rows.size()));
        addSummary("Code / Description added", bs.lastCode + " / " + bs.lastDescription);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
