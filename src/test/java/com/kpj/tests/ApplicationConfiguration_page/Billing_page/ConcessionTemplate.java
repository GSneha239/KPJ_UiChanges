package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named ConcessionTemplate — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Concession Template</b>.
 *
 * <ol>
 *   <li>Click <b>Application Configuration</b> → <b>Billing</b> → <b>Concession Template</b>; click <b>Add</b>.</li>
 *   <li>Enter Code + Description; pick a Group, enter a Percentage, click the form's own <b>Add</b> to
 *       append the group/percentage row.</li>
 *   <li>Click <b>Save</b>; verify the success toast, then verify the new row is stored in the list.</li>
 * </ol>
 *
 * <p>This test SAVES A REAL CONCESSION TEMPLATE on every run.</p>
 */
public class ConcessionTemplate extends DevHisBase {

    private static final int MAX_ATTEMPTS = 20;

    public ConcessionTemplate() { super("ApplicationConfig_Billing_ConcessionTemplate"); }

    public static void main(String[] args) {
        ConcessionTemplate t = new ConcessionTemplate();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Concession Template", "Application Configuration > Billing > Concession Template",
                "Add a Concession Template: Add, fill Code/Description, pick a Group + Percentage, add the row, Save. SAVES A REAL CONCESSION TEMPLATE.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.ConcessionTemplate ct =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.ConcessionTemplate(page);

        boolean onScreen = ct.navigateViaMenu();
        step(page, "Open Concession Template screen", "Click Application Configuration -> Billing -> Concession Template",
                "The Concession Template screen is shown", onScreen ? "Opened " + ct.currentScreen() : "Did NOT reach the screen (" + ct.currentScreen() + ")",
                onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean added = ct.clickAdd();
        step(page, "Click Add", "Click Add", "The Concession Template add form opens",
                added ? "Add form opened (" + ct.currentScreen() + ")" : "Problem — " + ct.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + ct.problems); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        int used = 0;
        for (int attempt = 0; attempt < MAX_ATTEMPTS && !ok; attempt++) {
            fill = ct.fillDetails(attempt);
            used++;
            boolean fillOk = ct.ok() && !fill.contains("(failed)");
            if (attempt == 0) step(page, "Fill the details and add the group row", "Enter Code, Description, pick a Group, enter Percentage, click Add",
                    "All fields are filled and the group row is added", fillOk ? fill : "Problem — " + ct.problems, fillOk ? "PASS" : "FAIL");
            if (!fillOk) { if (attempt != 0) continue; addSummary("Result", "FAILED — " + ct.problems); return; }

            toast = ct.submitAndGetToast();
            ok = ct.ok() && ct.saveSucceeded();
            if (!ok && ct.rejectedAsDuplicate() && attempt < MAX_ATTEMPTS - 1) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }

        step(page, "Verify success toast message", "Click Save; wait for the success toast", "'Concession Template Saved Successfully' toast",
                toast.isEmpty() ? "No toast appeared" : (ok ? toast + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Not saved — server returned: \"" + toast + "\""),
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

        addSummary("Code / Description", ct.lastCode + " / " + ct.lastDescription);
        addSummary("Attempts", String.valueOf(used));
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
