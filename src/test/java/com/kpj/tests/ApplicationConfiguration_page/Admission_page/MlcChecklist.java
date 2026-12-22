package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named MlcChecklist — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>MLC Check List</b> (medico-legal case checklist).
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
 * <p>This test SAVES A REAL CHECKLIST ITEM into the master on every run; it stays (it can only be made
 * inactive, which this test does not do).</p>
 */
public class MlcChecklist extends DevHisBase {

    public MlcChecklist() { super("ApplicationConfiguration_Admission_MlcChecklist"); }

    public static void main(String[] args) {
        MlcChecklist t = new MlcChecklist();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - MLC Check List", "Application Configuration > Admission > MLC Check List",
                "Read the existing checklist items; enter a new, unique Code + Description; Submit; verify the success toast. SAVES A REAL CHECKLIST ITEM.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.MlcChecklist mc =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.MlcChecklist(page);

        boolean on = mc.navigateViaMenu();
        step(page, "Open MLC Check List screen", "Click Application Configuration -> MLC Check List", "The MLC Check List screen is shown",
                on ? "Opened " + mc.currentScreen() : "Did NOT reach the screen (" + mc.currentScreen() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — MLC Check List not reached"); return; }

        List<String[]> rows = mc.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the checklist items already in the table", "Read the MLC Check List table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " checklist item(s) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing checklist items could not be read"); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            fill = mc.fillCodeAndDescription(rows, attempt);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    mc.ok() ? fill : "Problem — " + mc.problems, mc.ok() ? "PASS" : "FAIL");
            if (!mc.ok()) { if (attempt != 0) step(page, "Enter Code + Description (retry)", "Enter the Code + Description", "Both fields are accepted", "Problem — " + mc.problems, "FAIL"); addSummary("Result", "FAILED — " + mc.problems); return; }

            toast = mc.submitAndGetToast();
            ok = mc.ok() && mc.saveSucceeded();
            if (!ok && mc.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The checklist item is submitted", mc.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + mc.problems,
                mc.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : mc.searchByCode(mc.lastCode)) if (r[0].equalsIgnoreCase(mc.lastCode) && r[1].equalsIgnoreCase(mc.lastDescription)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }

        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing checklist items before", String.valueOf(rows.size()));
        addSummary("Code / Description added", mc.lastCode + " / " + mc.lastDescription);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
