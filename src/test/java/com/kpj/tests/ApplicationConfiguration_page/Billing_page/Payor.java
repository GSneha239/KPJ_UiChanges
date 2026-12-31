package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named Payor — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Payor</b> (list header "Receivable Master").
 *
 * <ol>
 *   <li>Click <b>Application Configuration</b> → <b>Billing</b> → <b>Payor</b>; click <b>Add</b>.</li>
 *   <li>Enter Payable Code, Payor name, Primary Phone No, Primary Contact Person, Email; select Payor Type
 *       and Payor Status.</li>
 *   <li>Click <b>Submit</b> → success toast → verify the new Payor is stored in the list (via its own
 *       Code filter).</li>
 * </ol>
 */
public class Payor extends DevHisBase {

    public Payor() { super("ApplicationConfig_Billing_Payor master"); }

    public static void main(String[] args) {
        Payor t = new Payor();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Payor master", "Application Configuration > Billing > Receivable Master",
                "Add a Payor: Add, fill Payable Code/Payor name/phone/contact/email, pick Payor Type + Status, Submit.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.Payor py =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.Payor(page);

        boolean onScreen = py.navigateViaMenu();
        step(page, "Open Payor screen", "Click Application Configuration -> Billing -> Payor", "The Receivable Master screen is shown",
                onScreen ? "Opened " + py.currentScreen() : "Did NOT reach the screen (" + py.currentScreen() + ")", onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean added = py.clickAdd();
        step(page, "Click Add", "Click Add", "The Payor add form opens",
                added ? "Add form opened (" + py.currentScreen() + ")" : "Problem — " + py.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + py.problems); return; }

        boolean disabled = py.typeAndStatusAreDisabled();
        if (disabled) {
            step(page, "Select Payor Type and Payor Status", "Select the required Payor Type and Payor Status dropdowns",
                    "Both dropdowns are selectable",
                    "App defect: Payor Type (#rc-type) and Payor Status (#rc-pstatus) are rendered permanently disabled on this Add form — confirmed on a fresh login. Their option lists ARE populated server-side, so the controls themselves are locked. A new Payor cannot be created via the UI at all right now.",
                    "FAIL");
            addSummary("Result", "GENUINE APP DEFECT — Add Payor's Payor Type/Payor Status dropdowns are disabled; not script-fixable, needs the dev team.");
            return;
        }

        String fill = py.fillDetails(0);
        boolean fillOk = py.ok() && !fill.isEmpty();
        step(page, "Fill the details", "Enter Payable Code, Payor name, Primary Phone No, Primary Contact Person, Email",
                "All required fields are filled", fillOk ? fill : "Problem — " + py.problems, fillOk ? "PASS" : "FAIL");
        if (!fillOk) { addSummary("Result", "FAILED — " + py.problems); return; }

        String toast = py.submitAndGetToast();
        String tl = toast == null ? "" : toast.toLowerCase();
        boolean ok = tl.contains("saved") || tl.contains("success") || tl.contains("added") || tl.contains("updated");
        step(page, "Verify success toast message", "Click Submit; wait for the success toast", "Success toast",
                toast == null || toast.isEmpty() ? "No toast appeared" : toast, ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : py.searchByCode(py.lastCode)) if (r[0].equalsIgnoreCase(py.lastCode) && r[1].equalsIgnoreCase(py.lastName)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Payable Code in the table's own filter", "The newly added Code + Name appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Payable Code / Payor", py.lastCode + " / " + py.lastName);
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
