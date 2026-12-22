package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named Group — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Group</b> (list header "Group Master").
 *
 * <ol>
 *   <li>Click <b>Application Configuration</b> → <b>Billing</b> → <b>Group</b>; click <b>Add</b>.</li>
 *   <li>Enter <b>Group Code</b> + <b>Group</b> name; tick the Group Location Details row and pick a
 *       Cost Centre; click <b>Submit</b>.</li>
 *   <li>Verify the success toast, then verify the new Group row is stored in the list (via the list's own
 *       global Search box, since the grid is paginated across 25-row pages).</li>
 * </ol>
 *
 * <p>This test SAVES A REAL GROUP on every run.</p>
 */
public class Group extends DevHisBase {

    private static final int MAX_ATTEMPTS = 20;

    public Group() { super("ApplicationConfig_Billing_Group"); }

    public static void main(String[] args) {
        Group t = new Group();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Group", "Application Configuration > Billing > Group",
                "Add a Group: Add, fill Group Code/Group name, tick the Location row + Cost Centre, Submit. SAVES A REAL GROUP.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.Group gm =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.Group(page);

        boolean onScreen = gm.navigateViaMenu();
        step(page, "Open Group screen", "Click Application Configuration -> Billing -> Group", "The Group Master screen is shown",
                onScreen ? "Opened " + gm.currentScreen() : "Did NOT reach the screen (" + gm.currentScreen() + ")", onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean added = gm.clickAdd();
        step(page, "Click Add", "Click Add", "The Group add form opens",
                added ? "Add form opened (" + gm.currentScreen() + ")" : "Problem — " + gm.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + gm.problems); return; }

        boolean fieldsDisabled = gm.codeAndNameAreDisabled();
        if (fieldsDisabled) {
            step(page, "Fill the details", "Enter Group Code, Group name, select the Location row and pick a Cost Centre", "All fields are filled",
                    "App defect: Group Code and Group name are rendered permanently disabled on this Add form — confirmed on a fresh login, unaffected by selecting the Location row, picking a Cost Centre, or any checkbox/radio. A new Group cannot be created via the UI at all right now.",
                    "FAIL");
            addSummary("Result", "GENUINE APP DEFECT — Add Group's Code/name fields are disabled; not script-fixable, needs the dev team.");
            return;
        }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        int used = 0;
        for (int attempt = 0; attempt < MAX_ATTEMPTS && !ok; attempt++) {
            fill = gm.fillDetails(attempt);
            used++;
            boolean fillOk = gm.ok() && !fill.contains("(failed)");
            if (attempt == 0) step(page, "Fill the details", "Enter Group Code, Group name, select the Location row and pick a Cost Centre",
                    "All fields are filled", fillOk ? fill : "Problem — " + gm.problems, fillOk ? "PASS" : "FAIL");
            if (!fillOk) { if (attempt != 0) continue; addSummary("Result", "FAILED — " + gm.problems); return; }

            toast = gm.submitAndGetToast();
            ok = gm.ok() && gm.saveSucceeded();
            if (!ok && gm.rejectedAsDuplicate() && attempt < MAX_ATTEMPTS - 1) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }

        step(page, "Verify success toast message", "Click Submit; wait for the success toast", "'Group Saved Successfully' toast",
                toast.isEmpty() ? "No toast appeared" : (ok ? toast + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Not saved — server returned: \"" + toast + "\""),
                ok ? "PASS" : "FAIL");

        boolean stored = false;
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && !stored) {
                stored = gm.foundInList(gm.lastCode, gm.lastName);
                if (!stored) page.waitForTimeout(500);
            }
        }
        step(page, "Verify entered data is stored", "Search the table for the new Group Code", "The newly added Group Code + Group name appears as a row",
                ok ? (stored ? "Confirmed in the table: " + gm.lastCode + " = " + gm.lastName : "The new row was NOT found in the table after the success toast")
                   : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Group Code / Group", gm.lastCode + " / " + gm.lastName);
        addSummary("Attempts", String.valueOf(used));
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
