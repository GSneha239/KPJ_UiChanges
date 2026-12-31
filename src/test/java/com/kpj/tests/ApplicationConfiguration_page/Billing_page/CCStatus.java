package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named CCStatus — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>CC Status</b> (menu label "Credit Admin Status"; on-screen
 * heading "CC Status list").
 *
 * <ol>
 *   <li>Open the screen; read the existing Code/Description rows.</li>
 *   <li>Select Form Name = "Credit Admin Status"; enter a new, unique <b>Code</b> + <b>Description</b>
 *       directly on the list page (there is no separate Add form on this redesigned screen).</li>
 *   <li>Click <b>Submit</b>; verify the success toast and that the row now appears in the list.</li>
 * </ol>
 *
 * <p>This test SAVES A REAL CC STATUS into the master on every run.</p>
 */
public class CCStatus extends DevHisBase {

    public CCStatus() { super("ApplicationConfig_Billing_Credit Admin Status"); }

    public static void main(String[] args) {
        CCStatus t = new CCStatus();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Credit Admin Status", "Application Configuration > Billing > Credit Admin Status",
                "Read the existing CC statuses; select Form Name, enter a new, unique Code + Description; Submit; verify the success toast. SAVES A REAL CC STATUS.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.CCStatus cc =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.CCStatus(page);

        boolean on = cc.navigateViaMenu();
        step(page, "Open CC Status screen", "Click Application Configuration -> Billing -> CC Status", "The CC Status screen is shown",
                on ? "Opened " + cc.currentScreen() : "Did NOT reach the screen (" + cc.currentScreen() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — CC Status not reached"); return; }

        List<String[]> rows = cc.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the CC statuses already in the table", "Read the CC Status table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " CC status(es) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing CC statuses could not be read"); return; }

        boolean formOk = cc.selectFormName();
        step(page, "Select Form Name", "Open the Form Name dropdown and pick \"Credit Admin Status\"", "\"Credit Admin Status\" is selected",
                formOk ? "Form Name set to Credit Admin Status" : "Problem — " + cc.problems, formOk ? "PASS" : "FAIL");
        if (!formOk) { addSummary("Result", "FAILED — " + cc.problems); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            fill = cc.fillCodeAndDescription(rows, attempt);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    cc.ok() ? fill : "Problem — " + cc.problems, cc.ok() ? "PASS" : "FAIL");
            if (!cc.ok()) { if (attempt != 0) step(page, "Enter Code + Description (retry)", "Enter the Code + Description", "Both fields are accepted", "Problem — " + cc.problems, "FAIL"); addSummary("Result", "FAILED — " + cc.problems); return; }

            toast = cc.submitAndGetToast();
            ok = cc.ok() && cc.saveSucceeded();
            if (!ok && cc.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The CC status is submitted", cc.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + cc.problems,
                cc.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : cc.searchByCode(cc.lastCode)) if (r[0].equalsIgnoreCase(cc.lastCode) && r[1].equalsIgnoreCase(cc.lastDescription)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing CC statuses before", String.valueOf(rows.size()));
        addSummary("Code / Description added", cc.lastCode + " / " + cc.lastDescription);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
