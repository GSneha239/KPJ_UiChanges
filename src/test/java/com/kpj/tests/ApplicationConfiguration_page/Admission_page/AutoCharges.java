package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named AutoCharges — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>Auto Charges</b>.
 *
 * <ol>
 *   <li>Click Application Configuration -> Auto Charges; click <b>Add</b>.</li>
 *   <li>Pick a random (non-header) <b>Service</b>; click the form's own <b>Add</b> to put it in the
 *       SERVICES list — retried with a different service up to 5 times if the server rejects it as a
 *       duplicate for this Location.</li>
 *   <li>Click <b>Submit</b>; verify the success toast.</li>
 * </ol>
 *
 * <p>This test SAVES A REAL AUTO CHARGE configuration on every run.</p>
 */
public class AutoCharges extends DevHisBase {

    public AutoCharges() { super("ApplicationConfig_Admission_Auto Charges Master"); }

    public static void main(String[] args) {
        AutoCharges t = new AutoCharges();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - Auto Charges Master", "Application Configuration > Admission > Auto Charges",
                "Add, pick a random Service, add it to the SERVICES list, Submit. SAVES A REAL AUTO CHARGE.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.AutoCharges ac =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.AutoCharges(page);

        boolean onScreen = ac.navigateViaMenu();
        step(page, "Open Auto Charges screen", "Click Application Configuration -> Auto Charges",
                "The Auto Charges screen is shown", onScreen ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")",
                onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — Auto Charges not reached"); return; }

        boolean added = ac.clickAdd();
        step(page, "Click Add", "Click Add", "The Add form opens", added ? "Form opened (" + page.url() + ")" : "Problem — " + ac.problems,
                added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + ac.problems); return; }

        String service = "", tried = "";
        boolean serviceAdded = false;
        for (int attempt = 0; attempt < 5 && !serviceAdded; attempt++) {
            service = ac.selectRandomService();
            if (service.isEmpty()) { tried += "(no service picked) "; continue; }
            ac.clickInnerAdd();
            serviceAdded = ac.serviceAdded(service);
            tried += service + (serviceAdded ? "(added) " : "(not added→next) ");
        }
        step(page, "Select a Service and add it to the list", "Pick a random Service; click the form's own Add",
                "The chosen Service appears in the SERVICES list", serviceAdded ? "Added: " + service + "  — tried: " + tried : "Problem — " + ac.problems + "; tried: " + tried,
                serviceAdded ? "PASS" : "FAIL");
        if (!serviceAdded) { addSummary("Result", "FAILED — no service could be added: " + tried); return; }

        String toast = ac.submitAndGetToast();
        String tl = toast == null ? "" : toast.toLowerCase();
        boolean ok = tl.contains("saved") || tl.contains("success") || tl.contains("added") || tl.contains("updated");
        step(page, "Click Submit & success toast", "Click Submit; wait for the success toast",
                "'Auto Charges saved successfully' toast",
                toast == null || toast.isEmpty() ? "No toast appeared" : (ok ? toast : "Not saved — server returned: \"" + toast + "\""),
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String s : ac.searchByService(service)) if (s.equalsIgnoreCase(service)) listed = s;
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Service in the table's own Services filter", "The newly added Service appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Service", service);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
