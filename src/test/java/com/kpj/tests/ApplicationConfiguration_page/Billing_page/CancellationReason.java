package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named CancellationReason — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Cancellation Reason</b>.
 *
 * <ol>
 *   <li>Open the screen; read the existing Code/Description rows.</li>
 *   <li>Select Form Name = "Cancellation Reason"; enter a new, unique <b>Code</b> + <b>Description</b>
 *       directly on the list page (there is no separate Add form on this redesigned screen).</li>
 *   <li>Click <b>Submit</b>; verify the success toast and that the row now appears in the list.</li>
 * </ol>
 *
 * <p>If the server rejects the pair as a duplicate, the next unused description is tried, up to three times.</p>
 *
 * <p>This test SAVES A REAL CANCELLATION REASON into the master on every run.</p>
 */
public class CancellationReason extends DevHisBase {

    public CancellationReason() { super("ApplicationConfig_Billing_CancellationReason"); }

    public static void main(String[] args) {
        CancellationReason t = new CancellationReason();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Cancellation Reason", "Application Configuration > Billing > Cancellation Reason",
                "Read the existing cancellation reasons; select Form Name, enter a new, unique Code + Description; Submit; verify the success toast. SAVES A REAL CANCELLATION REASON.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.CancellationReason cr =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.CancellationReason(page);

        boolean on = cr.navigateViaMenu();
        step(page, "Open Cancellation Reason screen", "Click Application Configuration -> Billing -> Cancellation Reason", "The Cancellation Reason screen is shown",
                on ? "Opened " + cr.currentScreen() : "Did NOT reach the screen (" + cr.currentScreen() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Cancellation Reason not reached"); return; }

        List<String[]> rows = cr.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the cancellation reasons already in the table", "Read the Cancellation Reason table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " cancellation reason(s) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing cancellation reasons could not be read"); return; }

        boolean formOk = cr.selectFormName();
        step(page, "Select Form Name", "Open the Form Name dropdown and pick \"Cancellation Reason\"", "\"Cancellation Reason\" is selected",
                formOk ? "Form Name set to Cancellation Reason" : "Problem — " + cr.problems, formOk ? "PASS" : "FAIL");
        if (!formOk) { addSummary("Result", "FAILED — " + cr.problems); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            fill = cr.fillCodeAndDescription(rows, attempt);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    cr.ok() ? fill : "Problem — " + cr.problems, cr.ok() ? "PASS" : "FAIL");
            if (!cr.ok()) { if (attempt != 0) step(page, "Enter Code + Description (retry)", "Enter the Code + Description", "Both fields are accepted", "Problem — " + cr.problems, "FAIL"); addSummary("Result", "FAILED — " + cr.problems); return; }

            toast = cr.submitAndGetToast();
            ok = cr.ok() && cr.saveSucceeded();
            if (!ok && cr.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The cancellation reason is submitted", cr.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + cr.problems,
                cr.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : cr.searchByCode(cr.lastCode)) if (r[0].equalsIgnoreCase(cr.lastCode) && r[1].equalsIgnoreCase(cr.lastDescription)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing cancellation reasons before", String.valueOf(rows.size()));
        addSummary("Code / Description added", cr.lastCode + " / " + cr.lastDescription);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
