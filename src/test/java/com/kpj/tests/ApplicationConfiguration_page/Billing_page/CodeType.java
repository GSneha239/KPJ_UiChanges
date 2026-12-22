package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named CodeType — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Code Type</b>.
 *
 * <ol>
 *   <li>Open the screen; read the existing Code/Description rows.</li>
 *   <li>Select Form Name = "Code Type"; enter a new, unique <b>Code</b> + <b>Description</b> directly on
 *       the list page (there is no separate Add form on this redesigned screen).</li>
 *   <li>Click <b>Submit</b>; verify the success toast and that the row now appears in the list.</li>
 * </ol>
 *
 * <p>If the server rejects the pair as a duplicate, the next unused description is tried, up to three times.</p>
 *
 * <p>This test SAVES A REAL CODE TYPE into the master on every run.</p>
 */
public class CodeType extends DevHisBase {

    public CodeType() { super("ApplicationConfig_Billing_CodeType"); }

    public static void main(String[] args) {
        CodeType t = new CodeType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Code Type", "Application Configuration > Billing > Code Type",
                "Read the existing code types; select Form Name, enter a new, unique Code + Description; Submit; verify the success toast. SAVES A REAL CODE TYPE.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.CodeType ct =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.CodeType(page);

        boolean on = ct.navigateViaMenu();
        step(page, "Open Code Type screen", "Click Application Configuration -> Billing -> Code Type", "The Code Type screen is shown",
                on ? "Opened " + ct.currentScreen() : "Did NOT reach the screen (" + ct.currentScreen() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Code Type not reached"); return; }

        List<String[]> rows = ct.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the code types already in the table", "Read the Code Type table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " code type(s) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing code types could not be read"); return; }

        boolean formOk = ct.selectFormName();
        step(page, "Select Form Name", "Open the Form Name dropdown and pick \"Code Type\"", "\"Code Type\" is selected",
                formOk ? "Form Name set to Code Type" : "Problem — " + ct.problems, formOk ? "PASS" : "FAIL");
        if (!formOk) { addSummary("Result", "FAILED — " + ct.problems); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            fill = ct.fillCodeAndDescription(rows, attempt);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    ct.ok() ? fill : "Problem — " + ct.problems, ct.ok() ? "PASS" : "FAIL");
            if (!ct.ok()) { if (attempt != 0) step(page, "Enter Code + Description (retry)", "Enter the Code + Description", "Both fields are accepted", "Problem — " + ct.problems, "FAIL"); addSummary("Result", "FAILED — " + ct.problems); return; }

            toast = ct.submitAndGetToast();
            ok = ct.ok() && ct.saveSucceeded();
            if (!ok && ct.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The code type is submitted", ct.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + ct.problems,
                ct.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : ct.searchByCode(ct.lastCode)) if (r[0].equalsIgnoreCase(ct.lastCode) && r[1].equalsIgnoreCase(ct.lastDescription)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing code types before", String.valueOf(rows.size()));
        addSummary("Code / Description added", ct.lastCode + " / " + ct.lastDescription);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
