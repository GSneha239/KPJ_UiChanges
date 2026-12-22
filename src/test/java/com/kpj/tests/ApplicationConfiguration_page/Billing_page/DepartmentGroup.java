package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named DepartmentGroup — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Department Group</b>.
 *
 * <ol>
 *   <li>Click <b>Application Configuration</b> → <b>Billing</b> → <b>Department Group</b>; click <b>Add</b>.</li>
 *   <li>Pick a <b>Department</b> and a <b>Group</b>; click <b>Submit</b>.</li>
 *   <li>Verify the success toast, then verify the new Department/Group row is stored in the list.</li>
 * </ol>
 *
 * <p>If the server rejects the pair as "already mapped", a different Department is retried, up to several
 * times.</p>
 *
 * <p>This test SAVES A REAL DEPARTMENT GROUP MAPPING on every run.</p>
 */
public class DepartmentGroup extends DevHisBase {

    private static final int MAX_ATTEMPTS = 20;

    public DepartmentGroup() { super("ApplicationConfig_Billing_DepartmentGroup"); }

    public static void main(String[] args) {
        DepartmentGroup t = new DepartmentGroup();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Department Group", "Application Configuration > Billing > Department Group",
                "Add a Department-Group mapping: Add, pick Department + Group, Submit. SAVES A REAL MAPPING.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.DepartmentGroup dg =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.DepartmentGroup(page);

        boolean onScreen = dg.navigateViaMenu();
        step(page, "Open Department Group screen", "Click Application Configuration -> Billing -> Department Group",
                "The Department Group screen is shown", onScreen ? "Opened " + dg.currentScreen() : "Did NOT reach the screen (" + dg.currentScreen() + ")",
                onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean added = dg.clickAdd();
        step(page, "Click Add", "Click Add", "The Department Group add form opens",
                added ? "Add form opened (" + dg.currentScreen() + ")" : "Problem — " + dg.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + dg.problems); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        int used = 0;
        for (int attempt = 0; attempt < MAX_ATTEMPTS && !ok; attempt++) {
            fill = dg.fillDetails(attempt);
            used++;
            boolean fillOk = dg.ok() && !fill.contains("(failed)") && !fill.contains("(none)");
            if (attempt == 0) step(page, "Select Department and Group", "Pick a Department and a Group", "Both dropdowns are set",
                    fillOk ? fill : "Problem — " + dg.problems, fillOk ? "PASS" : "FAIL");
            if (!fillOk) { if (attempt != 0) continue; addSummary("Result", "FAILED — " + dg.problems); return; }

            toast = dg.submitAndGetToast();
            ok = dg.ok() && dg.saveSucceeded();
            if (!ok && dg.rejectedAsDuplicate() && attempt < MAX_ATTEMPTS - 1) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The mapping is submitted",
                ok ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + dg.problems,
                ok ? "PASS" : (dg.problems.isEmpty() ? "FAIL" : "FAIL"));

        step(page, "Verify success toast message", "Read the toast shown after Submit", "'Department Group Saved Successfully' toast",
                toast.isEmpty() ? "No toast appeared" : (ok ? toast : "Not saved — server returned: \"" + toast + "\""), ok ? "PASS" : "FAIL");

        boolean stored = false;
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && !stored) {
                stored = dg.foundInList(dg.lastDepartment, dg.lastGroup);
                if (!stored) page.waitForTimeout(500);
            }
        }
        step(page, "Verify entered data is stored", "Search the table for the new Department + Group", "The newly added mapping appears as a row",
                ok ? (stored ? "Confirmed in the table: " + dg.lastDepartment + " = " + dg.lastGroup : "The new row was NOT found in the table after the success toast")
                   : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Department / Group", dg.lastDepartment + " / " + dg.lastGroup);
        addSummary("Attempts", String.valueOf(used));
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
