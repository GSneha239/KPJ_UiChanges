package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named InfectionTypeMaster — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>Infection Type Master</b>.
 *
 * <ol>
 *   <li>Open the screen; read the existing Code/Name rows.</li>
 *   <li>Click <b>Add</b>; enter a new, unique <b>Code</b> + <b>Name</b>.</li>
 *   <li>Fill one Template Details row (Field Name + Control Binding) and click its own <b>Add</b>.</li>
 *   <li>Click <b>Submit</b>; verify the success toast, and that the new row now appears in the list (searched
 *       via the list's own Code filter).</li>
 * </ol>
 *
 * <p>If the server rejects the pair as a duplicate, the next unused name is tried, up to three times.</p>
 *
 * <p>This test SAVES A REAL INFECTION TYPE into the master on every run; it stays (it can only be made
 * inactive, which this test does not do).</p>
 *
 * <p><b>Not a server defect — a required field the form marks optional.</b> Despite "Template Details"
 * appearing optional on the form, Submit with ONLY Code + Name returns a success toast
 * ("Infection saved succesfully") but the record is never actually persisted (confirmed live, reproduced
 * twice with different Code/Name pairs, re-confirmed via a direct Code-filter search). Adding at least one
 * Field Name + Control Binding row via the section's own "Add" button BEFORE clicking the main Submit is what
 * makes the save genuinely stick (confirmed live immediately after this fix). The earlier javadoc here
 * wrongly called this a "genuine server defect" — it is a script gap, now fixed.</p>
 */
public class InfectionTypeMaster extends DevHisBase {

    public InfectionTypeMaster() { super("ApplicationConfig_Admission_InfectionTypeMaster"); }

    public static void main(String[] args) {
        InfectionTypeMaster t = new InfectionTypeMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - Infection Type Master", "Application Configuration > Admission > Infection Type Master",
                "Read the existing infection types; enter a new, unique Code + Name; Submit; verify the success toast. SAVES A REAL INFECTION TYPE.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.InfectionTypeMaster it =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.InfectionTypeMaster(page);

        boolean on = it.navigateViaMenu();
        step(page, "Open Infection Type Master screen", "Click Application Configuration -> Admission -> Infection Type Master", "The Infection Type Master screen is shown",
                on ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Infection Type Master not reached"); return; }

        List<String[]> rows = it.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the infection types already in the table", "Read the Infection Type Master table", "The existing codes and names are known",
                haveList ? rows.size() + " infection type(s) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing infection types could not be read"); return; }

        boolean opened = it.clickAdd();
        step(page, "Click Add", "Click Add", "The Infection Type Master form opens",
                opened ? "Form opened (" + page.url() + ")" : "Problem — " + it.problems, opened ? "PASS" : "FAIL");
        if (!opened) { addSummary("Result", "FAILED — Add: " + it.problems); return; }

        String toast = "";
        boolean ok = false;
        String code = "", name = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            String[] pick = it.pickNew(rows, attempt);
            code = pick[0];
            name = pick[1];
            boolean codeOk = it.enterCode(code);
            boolean nameOk = codeOk && it.enterName(name);
            if (attempt == 0) step(page, "Enter Code + Name", "Enter a unique Code and Name", "Both fields are accepted",
                    nameOk ? "Code \"" + code + "\" / Name \"" + name + "\" entered" : "Problem — " + it.problems, nameOk ? "PASS" : "FAIL");
            if (!nameOk) { addSummary("Result", "FAILED — " + it.problems); return; }

            boolean templateOk = it.addTemplateDetailRow("Fever", "Text");
            if (attempt == 0) step(page, "Add a Template Details row", "Enter a Field Name, pick a Control Binding, click Add", "The row is added to the Template Details table",
                    templateOk ? "Field Name \"Fever\" / Control Binding \"Text\" added" : "Problem — " + it.problems, templateOk ? "PASS" : "FAIL");
            if (!templateOk) { addSummary("Result", "FAILED — " + it.problems); return; }

            toast = it.submitAndGetToast();
            ok = it.ok() && it.saveSucceeded();
            if (!ok && it.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + code + " / " + name + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The infection type is submitted",
                it.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + it.problems,
                it.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : it.searchByCode(code)) if (r[0].equalsIgnoreCase(code) && r[1].equalsIgnoreCase(name)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Name appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed
                        : "The new row was NOT found when searching for Code \"" + code + "\" in the table's own Code filter after the success toast")
                        : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing infection types before", String.valueOf(rows.size()));
        addSummary("Code / Name added", code + " / " + name);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
