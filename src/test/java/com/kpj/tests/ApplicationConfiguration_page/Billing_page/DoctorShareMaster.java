package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named DoctorShareMaster — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>Doctor Share</b> (list header "Doctor Share Master").
 *
 * <ol>
 *   <li>Open the screen; pick Pricing Policy = "SELFPAY / CASH CUSTOMER", Group = "Doctor Procedure"
 *       (confirmed live to be the one combination with real Doctor Share data — several others, including
 *       "Bed", return zero services); click Search.</li>
 *   <li>Filter the services grid down to one Service Code; tick it.</li>
 *   <li>Pick Payable Type = "Consultant"; click Search to list doctors for that service.</li>
 *   <li>Tick a doctor row and type a Share Percentage; click <b>Save</b>.</li>
 *   <li>Verify the success toast, then re-run the same search and verify the SAME doctor/class row's Share
 *       Percentage input now holds the saved value.</li>
 * </ol>
 *
 * <p>This test SAVES A REAL DOCTOR SHARE PERCENTAGE on every run (overwrites whatever value that doctor/
 * class/service combination already had).</p>
 */
public class DoctorShareMaster extends DevHisBase {

    private static final int MAX_ATTEMPTS = 3;

    public DoctorShareMaster() { super("ApplicationConfig_Billing_DoctorShareMaster"); }

    public static void main(String[] args) {
        DoctorShareMaster t = new DoctorShareMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - Doctor Share", "Application Configuration > Billing > Doctor Share",
                "Pick a Pricing Policy/Group with real Doctor Share data, tick a service, pick a Payable Type, "
                        + "tick a doctor row, set a Share Percentage, Save. SAVES A REAL DOCTOR SHARE PERCENTAGE.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.DoctorShareMaster ds =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.DoctorShareMaster(page);

        boolean onScreen = ds.navigateViaMenu();
        step(page, "Open Doctor Share Master screen", "Click Application Configuration -> Billing -> Doctor Share",
                "The Doctor Share Master screen is shown", onScreen ? "Opened " + ds.currentScreen() : "Did NOT reach the screen (" + ds.currentScreen() + ")",
                onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean ppGroupOk = ds.selectPricingPolicyAndGroup();
        step(page, "Select Pricing Policy and Group", "Pick Pricing Policy \"" + ds.PRICING_POLICY + "\" and Group \"" + ds.GROUP + "\"",
                "Both dropdowns are set", ppGroupOk ? "Pricing Policy = " + ds.PRICING_POLICY + " | Group = " + ds.GROUP : "Problem — " + ds.problems,
                ppGroupOk ? "PASS" : "FAIL");
        if (!ppGroupOk) { addSummary("Result", "FAILED — " + ds.problems); return; }

        boolean serviceSearchOk = ds.searchServices();
        step(page, "Search services", "Click Search (List of Services)", "The services grid is populated",
                serviceSearchOk ? "Services grid loaded" : "Problem — " + ds.problems, serviceSearchOk ? "PASS" : "FAIL");
        if (!serviceSearchOk) { addSummary("Result", "FAILED — " + ds.problems); return; }

        boolean serviceTicked = false;
        String[] doctorRow = {"", ""};
        String pct = "";
        int used = 0;
        for (int attempt = 0; attempt < MAX_ATTEMPTS && doctorRow[0].isEmpty(); attempt++) {
            used++;
            String code = com.kpj.pages.ApplicationConfiguration_page.Billing_page.DoctorShareMaster.serviceCodeForAttempt(attempt);
            serviceTicked = ds.filterAndTickService(code);
            if (attempt == 0) step(page, "Filter and tick a service", "Filter the services grid to \"" + code + "\" and tick its row",
                    "The row is ticked", serviceTicked ? "Ticked service " + code : "Problem — " + ds.problems, serviceTicked ? "PASS" : "FAIL");
            if (!serviceTicked) continue;

            boolean payableOk = ds.selectPayableType();
            if (!payableOk) continue;
            boolean docSearchOk = ds.searchDoctors();
            if (!docSearchOk) continue;

            pct = String.valueOf(5 + (Math.abs(System.nanoTime()) % 16));
            doctorRow = ds.tickDoctorRowAndSetPercentage(attempt, pct);
        }
        boolean gotDoctor = !doctorRow[0].isEmpty();
        step(page, "Pick Payable Type, search doctors, tick a row and set Share Percentage",
                "Pick Payable Type \"" + ds.PAYABLE_TYPE + "\", Search, tick a doctor row, type a Share Percentage",
                "A doctor/class row is ticked with a Share Percentage",
                gotDoctor ? "Doctor=" + doctorRow[0] + " | Class=" + doctorRow[1] + " | Share Percentage=" + pct + (used > 1 ? "  [retried " + (used - 1) + "x]" : "")
                          : "Problem — " + ds.problems,
                gotDoctor ? "PASS" : "FAIL");
        if (!gotDoctor) { addSummary("Result", "FAILED — " + ds.problems); return; }

        String toast = ds.submitAndGetToast();
        boolean ok = ds.ok() && ds.saveSucceeded();
        step(page, "Verify success toast message", "Click Save; wait for the success toast", "'Doctor Share Saved Successfully' toast",
                toast.isEmpty() ? "No toast appeared" : (ok ? toast : "Not saved — server returned: \"" + toast + "\""), ok ? "PASS" : "FAIL");

        String storedPct = "";
        if (ok) {
            boolean rePp = ds.selectPricingPolicyAndGroup() && ds.searchServices();
            boolean reFilter = rePp && ds.filterAndTickService(ds.lastServiceCode);
            boolean rePayable = reFilter && ds.selectPayableType() && ds.searchDoctors();
            if (rePayable) storedPct = ds.readPercentageFor(doctorRow[0], doctorRow[1]);
        }
        boolean stored = ok && pct.equals(storedPct);
        step(page, "Verify entered data is stored", "Re-search the same service/payable type and read the same doctor row's Share Percentage",
                "The Share Percentage input holds the value just saved",
                ok ? (stored ? "Confirmed: " + doctorRow[0] + " / " + doctorRow[1] + " now shows Share Percentage = " + storedPct
                             : "Expected " + pct + " but the row showed \"" + storedPct + "\" after re-searching")
                   : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Service / Doctor / Class", ds.lastServiceCode + " / " + doctorRow[0] + " / " + doctorRow[1]);
        addSummary("Share Percentage set", pct);
        addSummary("Attempts", String.valueOf(used));
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\")");
    }
}
