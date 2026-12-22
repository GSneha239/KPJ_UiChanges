package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named ServiceConfiguration — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Service Configuration</b>.
 *
 * <ol>
 *   <li>Click <b>Application Configuration</b> → <b>Billing</b> → <b>Service Configuration</b>; click
 *       <b>Add</b>.</li>
 *   <li>Select a Service; tick the Registration Location row's Select checkbox and set its Processing
 *       Location; click <b>Submit</b> → success toast.</li>
 *   <li>Verify the new row is stored in the list (the list has no filter box, so this scans the rendered
 *       rows for the Service name).</li>
 * </ol>
 */
public class ServiceConfiguration extends DevHisBase {

    private static final int MAX_ATTEMPTS = 20;

    public ServiceConfiguration() { super("ApplicationConfig_Billing_ServiceConfiguration"); }

    public static void main(String[] args) {
        ServiceConfiguration t = new ServiceConfiguration();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Service Configuration", "Application Configuration > Billing > Service Configuration",
                "Add a Service Configuration: Add, select a Service, select its Registration Location row + Processing Location, Submit. "
                        + "On 'already exists', retry with a different Service.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.ServiceConfiguration sc =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.ServiceConfiguration(page);

        boolean onScreen = sc.navigateViaMenu();
        step(page, "Open Service Configuration screen", "Click Application Configuration -> Billing -> Service Configuration",
                "The Service Configuration screen is shown",
                onScreen ? "Opened " + sc.currentScreen() : "Did NOT reach the screen (" + sc.currentScreen() + ")", onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean added = sc.clickAdd();
        step(page, "Click Add", "Click Add", "The Service Configuration add form opens",
                added ? "Add form opened (" + sc.currentScreen() + ")" : "Problem — " + sc.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + sc.problems); return; }

        String fill = "", toast = "";
        boolean ok = false, exists = false;
        int used = 0;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            fill = sc.fillDetails(attempt);
            used++;
            if (!sc.ok()) { toast = ""; break; }
            toast = sc.submitAndGetToast();
            String tl = toast == null ? "" : toast.toLowerCase();
            ok = tl.contains("saved") || tl.contains("success") || tl.contains("added") || tl.contains("updated");
            exists = tl.contains("exist") || tl.contains("already");
            if (ok || !exists) break;
            if (!sc.navigateViaMenu() || !sc.clickAdd()) break;
        }

        boolean fillOk = sc.ok() && fill.contains("Service=") && !fill.contains("Service= ");
        step(page, "Select Service, Registration Location row, Processing Location",
                "Select a Service; tick the Registration Location row's Select checkbox; set its Processing Location",
                "The Service and its row are selected", fillOk ? fill : "Problem — " + sc.problems, fillOk ? "PASS" : "FAIL");

        String actual = toast == null || toast.isEmpty() ? "No toast appeared"
                : (ok ? toast : (exists ? "Still 'already exists' after " + used + " attempt(s): \"" + toast + "\""
                                         : "Save not confirmed — server returned: \"" + toast + "\""));
        step(page, "Verify success toast message", "Click Submit; on 'already exists' try a different Service and Submit again",
                "'Service Saved Successfully' toast", actual, ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String r : sc.existing()) if (r.toLowerCase().contains(sc.lastService.toLowerCase())) listed = r;
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Scan the list's rendered rows for the newly added Service", "The newly added Service appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Service", sc.lastService);
        addSummary("Attempts", String.valueOf(used));
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
