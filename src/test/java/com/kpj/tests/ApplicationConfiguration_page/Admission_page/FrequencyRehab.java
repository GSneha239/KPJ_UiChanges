package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named FrequencyRehab — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>FrequencyRehab</b>.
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
 * <p>This test SAVES A REAL FREQUENCY REHAB entry into the master on every run; it stays (it can only be
 * made inactive, which this test does not do).</p>
 */
public class FrequencyRehab extends DevHisBase {

    public FrequencyRehab() { super("ApplicationConfig_Admission_FrequencyRehab"); }

    public static void main(String[] args) {
        FrequencyRehab t = new FrequencyRehab();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - FrequencyRehab", "Application Configuration > Admission > FrequencyRehab",
                "Read the existing frequency rehab entries; enter a new, unique Code + Description; Submit; verify the success toast. SAVES A REAL ENTRY.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.FrequencyRehab fr =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.FrequencyRehab(page);

        boolean on = fr.navigateViaMenu();
        step(page, "Open FrequencyRehab screen", "Click Application Configuration -> Admission -> FrequencyRehab", "The FrequencyRehab screen is shown",
                on ? "Opened " + fr.currentScreen() : "Did NOT reach the screen (" + fr.currentScreen() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — FrequencyRehab not reached"); return; }

        List<String[]> rows = fr.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the entries already in the table", "Read the FrequencyRehab table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " entry(ies) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing entries could not be read"); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            fill = fr.fillCodeAndDescription(rows, attempt);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    fr.ok() ? fill : "Problem — " + fr.problems, fr.ok() ? "PASS" : "FAIL");
            if (!fr.ok()) { if (attempt != 0) step(page, "Enter Code + Description (retry)", "Enter the Code + Description", "Both fields are accepted", "Problem — " + fr.problems, "FAIL"); addSummary("Result", "FAILED — " + fr.problems); return; }

            toast = fr.submitAndGetToast();
            ok = fr.ok() && fr.saveSucceeded();
            if (!ok && fr.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The entry is submitted", fr.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + fr.problems,
                fr.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : fr.searchByCode(fr.lastCode)) if (r[0].equalsIgnoreCase(fr.lastCode) && r[1].equalsIgnoreCase(fr.lastDescription)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }

        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing entries before", String.valueOf(rows.size()));
        addSummary("Code / Description added", fr.lastCode + " / " + fr.lastDescription);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
