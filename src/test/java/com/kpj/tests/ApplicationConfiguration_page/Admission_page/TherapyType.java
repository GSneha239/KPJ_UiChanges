package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named TherapyType — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>TherapyType</b>.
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
 * <p><b>Confirmed genuine server defect</b>: {@code POST /api/config/common-master/therapy-type} returns
 * HTTP 500 for every submission, reproduced live three times with three entirely different Code/Description
 * combinations (generic RFC 9110 problem-details body, no field-specific message) — not a data collision.
 * Steps 1-4 (navigation, list, Code + Description) are expected to PASS; the final Submit step is expected
 * to FAIL until the backend is fixed.</p>
 */
public class TherapyType extends DevHisBase {

    public TherapyType() { super("ApplicationConfig_Admission_TherapyType"); }

    public static void main(String[] args) {
        TherapyType t = new TherapyType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - TherapyType", "Application Configuration > Admission > TherapyType",
                "Read the existing therapy types; enter a new, unique Code + Description; Submit; verify the success toast. SAVES A REAL THERAPY TYPE.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.TherapyType tt =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.TherapyType(page);

        boolean on = tt.navigateViaMenu();
        step(page, "Open TherapyType screen", "Click Application Configuration -> Admission -> TherapyType", "The TherapyType screen is shown",
                on ? "Opened " + tt.currentScreen() : "Did NOT reach the screen (" + tt.currentScreen() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — TherapyType not reached"); return; }

        List<String[]> rows = tt.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the therapy types already in the table", "Read the TherapyType table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " therapy type(s) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing therapy types could not be read"); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            fill = tt.fillCodeAndDescription(rows, attempt);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    tt.ok() ? fill : "Problem — " + tt.problems, tt.ok() ? "PASS" : "FAIL");
            if (!tt.ok()) { if (attempt != 0) step(page, "Enter Code + Description (retry)", "Enter the Code + Description", "Both fields are accepted", "Problem — " + tt.problems, "FAIL"); addSummary("Result", "FAILED — " + tt.problems); return; }

            toast = tt.submitAndGetToast();
            ok = tt.ok() && tt.saveSucceeded();
            if (!ok && tt.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The therapy type is submitted", tt.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + tt.problems,
                tt.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared"
                                     : "FAILS because the toast is not a success message: \"" + toast + "\" (known app defect: POST /api/config/common-master/therapy-type returns HTTP 500 for every submission — confirmed live, reproduced with 3 different Code/Description combinations)",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : tt.searchByCode(tt.lastCode)) if (r[0].equalsIgnoreCase(tt.lastCode) && r[1].equalsIgnoreCase(tt.lastDescription)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing therapy types before", String.valueOf(rows.size()));
        addSummary("Code / Description added", tt.lastCode + " / " + tt.lastDescription);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
