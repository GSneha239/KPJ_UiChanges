package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named CurrencyMaster — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Currency Master</b>.
 *
 * <ol>
 *   <li>Click <b>Application Configuration</b> → <b>Billing</b> → <b>Currency Master</b>; click <b>Add</b>.</li>
 *   <li>Enter Code, Description, Percentage, Higher/Lower Denomination; click <b>Submit</b>.</li>
 *   <li>Verify the success toast; Submit stays on the Add form, so click <b>Back</b> to reach the list and
 *       verify the new row is stored.</li>
 * </ol>
 *
 * <p>This test SAVES A REAL CURRENCY on every run.</p>
 */
public class CurrencyMaster extends DevHisBase {

    private static final int MAX_ATTEMPTS = 20;

    public CurrencyMaster() { super("ApplicationConfig_Billing_CurrencyMaster"); }

    public static void main(String[] args) {
        CurrencyMaster t = new CurrencyMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Currency Master", "Application Configuration > Billing > Currency Master",
                "Add a Currency: Add, fill Code/Description/Percentage/Higher-Lower Denomination, Submit. SAVES A REAL CURRENCY.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.CurrencyMaster cu =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.CurrencyMaster(page);

        boolean onScreen = cu.navigateViaMenu();
        step(page, "Open Currency Master screen", "Click Application Configuration -> Billing -> Currency Master",
                "The Currency Master screen is shown", onScreen ? "Opened " + cu.currentScreen() : "Did NOT reach the screen (" + cu.currentScreen() + ")",
                onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean added = cu.clickAdd();
        step(page, "Click Add", "Click Add", "The Currency add form opens",
                added ? "Add form opened (" + cu.currentScreen() + ")" : "Problem — " + cu.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + cu.problems); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        int used = 0;
        for (int attempt = 0; attempt < MAX_ATTEMPTS && !ok; attempt++) {
            fill = cu.fillDetails(attempt);
            used++;
            boolean fillOk = cu.ok() && !fill.contains("(failed)");
            if (attempt == 0) step(page, "Fill the details", "Enter Code, Description, Percentage, Higher/Lower Denomination",
                    "All fields are filled", fillOk ? fill : "Problem — " + cu.problems, fillOk ? "PASS" : "FAIL");
            if (!fillOk) { if (attempt != 0) continue; addSummary("Result", "FAILED — " + cu.problems); return; }

            toast = cu.submitAndGetToast();
            ok = cu.ok() && cu.saveSucceeded();
            if (!ok && cu.rejectedAsDuplicate() && attempt < MAX_ATTEMPTS - 1) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }

        step(page, "Verify success toast message", "Click Submit; wait for the success toast", "'Currency Saved Successfully' toast",
                toast.isEmpty() ? "No toast appeared" : (ok ? toast + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Not saved — server returned: \"" + toast + "\""),
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            boolean back = cu.backToList();
            step(page, "Return to the list", "Click Back", "The Currency Master list is shown",
                    back ? "Back on " + cu.currentScreen() : "Could not return to the list — " + cu.problems, back ? "PASS" : "FAIL");
            if (back) {
                long end = System.currentTimeMillis() + 15000;
                while (System.currentTimeMillis() < end && listed.isEmpty()) {
                    for (String[] r : cu.searchByCode(cu.lastCode)) if (r[0].equalsIgnoreCase(cu.lastCode) && r[1].equalsIgnoreCase(cu.lastDescription)) listed = r[0] + " = " + r[1];
                    if (listed.isEmpty()) page.waitForTimeout(500);
                }
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Code / Description", cu.lastCode + " / " + cu.lastDescription);
        addSummary("Attempts", String.valueOf(used));
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
