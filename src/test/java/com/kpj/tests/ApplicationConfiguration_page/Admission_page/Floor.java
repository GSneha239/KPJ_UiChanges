package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named Floor — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>Floor</b>.
 *
 * <ol>
 *   <li>Open the screen; read the existing Code/Description rows.</li>
 *   <li>Enter a new, unique <b>Code</b> + <b>Description</b> directly on the list page (there is no
 *       separate Add form on this redesigned screen).</li>
 *   <li>Click <b>Submit</b>; verify the success toast and that the row now appears in the list.</li>
 * </ol>
 *
 * <p>If the server rejects the pair as a duplicate, the next unused description is tried, up to three times.</p>
 *
 * <p>This test SAVES A REAL FLOOR into the master on every run; it stays (it can only be made inactive,
 * which this test does not do).</p>
 */
public class Floor extends DevHisBase {

    public Floor() { super("ApplicationConfiguration_Admission_Floor"); }

    public static void main(String[] args) {
        Floor t = new Floor();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - Floor", "Application Configuration > Admission > Floor",
                "Read the existing floors; enter a new, unique Code + Description; Submit; verify the success toast. SAVES A REAL FLOOR.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.Floor fl =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.Floor(page);

        boolean on = fl.navigateViaMenu();
        step(page, "Open Floor screen", "Click Application Configuration -> Floor", "The Floor screen is shown",
                on ? "Opened " + fl.currentScreen() : "Did NOT reach the screen (" + fl.currentScreen() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Floor not reached"); return; }

        List<String[]> rows = fl.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the floors already in the table", "Read the Floor table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " floor(s) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing floors could not be read"); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            fill = fl.fillCodeAndDescription(rows, attempt);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    fl.ok() ? fill : "Problem — " + fl.problems, fl.ok() ? "PASS" : "FAIL");
            if (!fl.ok()) { if (attempt != 0) step(page, "Enter Code + Description (retry)", "Enter the Code + Description", "Both fields are accepted", "Problem — " + fl.problems, "FAIL"); addSummary("Result", "FAILED — " + fl.problems); return; }

            toast = fl.submitAndGetToast();
            ok = fl.ok() && fl.saveSucceeded();
            if (!ok && fl.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The floor is submitted", fl.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + fl.problems,
                fl.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : fl.searchByCode(fl.lastCode)) if (r[0].equalsIgnoreCase(fl.lastCode) && r[1].equalsIgnoreCase(fl.lastDescription)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing floors before", String.valueOf(rows.size()));
        addSummary("Code / Description added", fl.lastCode + " / " + fl.lastDescription);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
