package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named Service — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Service</b> (list header "Service Master").
 *
 * <ol>
 *   <li>Click <b>Application Configuration</b> → <b>Billing</b> → <b>Service</b>; click <b>Add</b>.</li>
 *   <li>Enter Service Code + Service Name, select Group + Sub Group, tick a Pricing Policy.</li>
 *   <li>Click <b>Submit</b> → success toast → verify the new Service is stored in the list (via its own
 *       Code filter).</li>
 * </ol>
 */
public class Service extends DevHisBase {

    public Service() { super("ApplicationConfig_Billing_Service Master"); }

    public static void main(String[] args) {
        Service t = new Service();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Service Master", "Application Configuration > Billing > Service Master",
                "Add a Service: Add, fill Service Code/Name, select Group/Sub Group, tick a Pricing Policy, Submit.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.Service sv =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.Service(page);

        boolean onScreen = sv.navigateViaMenu();
        step(page, "Open Service screen", "Click Application Configuration -> Billing -> Service", "The Service Master screen is shown",
                onScreen ? "Opened " + sv.currentScreen() : "Did NOT reach the screen (" + sv.currentScreen() + ")", onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean added = sv.clickAdd();
        step(page, "Click Add", "Click Add", "The Service add form opens",
                added ? "Add form opened (" + sv.currentScreen() + ")" : "Problem — " + sv.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + sv.problems); return; }

        String fill = sv.fillDetails(0, 1);
        boolean fillOk = sv.ok() && !fill.isEmpty();
        step(page, "Fill the details", "Enter Service Code/Name, select Group/Sub Group, tick a Pricing Policy",
                "All required fields are filled", fillOk ? fill : "Problem — " + sv.problems, fillOk ? "PASS" : "FAIL");
        if (!fillOk) { addSummary("Result", "FAILED — " + sv.problems); return; }

        String toast = sv.submitAndGetToast();
        String tl = toast == null ? "" : toast.toLowerCase();
        boolean ok = tl.contains("saved") || tl.contains("success") || tl.contains("added") || tl.contains("updated");
        step(page, "Verify success toast message", "Click Submit; wait for the success toast", "'Service Details Saved Successfully' toast",
                toast == null || toast.isEmpty() ? "No toast appeared" : toast, ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String r : sv.searchByCode(sv.lastCode)) if (r.toLowerCase().contains(sv.lastCode.toLowerCase()) && r.toLowerCase().contains(sv.lastName.toLowerCase())) listed = r;
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Filter Code box", "The newly added Code + Name appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Service Code / Name", sv.lastCode + " / " + sv.lastName);
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
