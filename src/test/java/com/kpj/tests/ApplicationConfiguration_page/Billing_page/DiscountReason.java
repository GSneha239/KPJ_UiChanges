package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named DiscountReason — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Discount Reason</b> (renamed <b>Concession Reason</b> in
 * the redesigned UI — confirmed live, no "Discount" menu entry exists at all).
 *
 * <ol>
 *   <li>Open the screen; read the existing Code/Description rows.</li>
 *   <li>Select Form Name = "Concession Reason"; enter a new, unique <b>Code</b> + <b>Description</b>
 *       directly on the list page (there is no separate Add form on this redesigned screen).</li>
 *   <li>Click <b>Submit</b>; verify the success toast and that the row now appears in the list.</li>
 * </ol>
 *
 * <p>If the server rejects the pair as a duplicate, the next unused description is tried, up to three times.</p>
 *
 * <p>This test SAVES A REAL CONCESSION REASON into the master on every run.</p>
 */
public class DiscountReason extends DevHisBase {

    public DiscountReason() { super("ApplicationConfig_Billing_Concession Reason"); }

    public static void main(String[] args) {
        DiscountReason t = new DiscountReason();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Concession Reason", "Application Configuration > Billing > Concession Reason",
                "Renamed \"Concession Reason\" in the redesigned UI. Read the existing reasons; select Form Name, enter a new, "
                        + "unique Code + Description; Submit; verify the success toast. SAVES A REAL CONCESSION REASON.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.DiscountReason dr =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.DiscountReason(page);

        boolean on = dr.navigateViaMenu();
        step(page, "Open Discount Reason (Concession Reason) screen", "Click Application Configuration -> Billing -> Discount Reason",
                "The Concession Reason screen is shown",
                on ? "Opened " + dr.currentScreen() : "Did NOT reach the screen (" + dr.currentScreen() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Discount Reason / Concession Reason not reached"); return; }

        List<String[]> rows = dr.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the reasons already in the table", "Read the Concession Reason table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " reason(s) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing reasons could not be read"); return; }

        boolean formOk = dr.selectFormName();
        step(page, "Select Form Name", "Open the Form Name dropdown and pick \"Concession Reason\"", "\"Concession Reason\" is selected",
                formOk ? "Form Name set to Concession Reason" : "Problem — " + dr.problems, formOk ? "PASS" : "FAIL");
        if (!formOk) { addSummary("Result", "FAILED — " + dr.problems); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            fill = dr.fillCodeAndDescription(rows, attempt);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    dr.ok() ? fill : "Problem — " + dr.problems, dr.ok() ? "PASS" : "FAIL");
            if (!dr.ok()) { if (attempt != 0) step(page, "Enter Code + Description (retry)", "Enter the Code + Description", "Both fields are accepted", "Problem — " + dr.problems, "FAIL"); addSummary("Result", "FAILED — " + dr.problems); return; }

            toast = dr.submitAndGetToast();
            ok = dr.ok() && dr.saveSucceeded();
            if (!ok && dr.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The reason is submitted", dr.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + dr.problems,
                dr.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : dr.searchByCode(dr.lastCode)) if (r[0].equalsIgnoreCase(dr.lastCode) && r[1].equalsIgnoreCase(dr.lastDescription)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing reasons before", String.valueOf(rows.size()));
        addSummary("Code / Description added", dr.lastCode + " / " + dr.lastDescription);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
