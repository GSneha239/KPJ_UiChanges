package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

// The page object is also named Ward — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>Ward</b>.
 *
 * <ol>
 *   <li>Open the screen; click <b>Add</b>.</li>
 *   <li>Enter a unique <b>Code</b> + <b>Remark</b>; select a <b>Floor</b>.</li>
 *   <li>Click <b>Submit</b> — expect the success toast.</li>
 * </ol>
 *
 * <p><b>Known app defect, not script-fixable</b>: {@code POST /api/ipd/masters/ward/save} returns HTTP 500
 * for every submission, confirmed live twice with two entirely different Code/Remark/Floor combinations —
 * the server itself is broken on this environment. Steps 1-4 (navigation, form, fields, Floor) are expected
 * to PASS; step 5 (Submit) is expected to FAIL until the backend is fixed.</p>
 */
public class Ward extends DevHisBase {

    public Ward() { super("ApplicationConfig_Admission_Ward Master"); }

    public static void main(String[] args) {
        Ward t = new Ward();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - Ward Master", "Application Configuration > Admission > Ward Master",
                "Add, enter Code + Remark, select a Floor, Submit. Known defect: ward/save returns HTTP 500.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.Ward ward =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.Ward(page);

        boolean on = ward.navigateViaMenu();
        step(page, "Open Ward screen", "Click Application Configuration -> Admission -> Ward", "The Ward screen is shown",
                on ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Ward not reached"); return; }

        boolean added = ward.clickAdd();
        step(page, "Click Add", "Click Add", "The Ward add form opens",
                added ? "Add clicked" : "Add did NOT open — " + ward.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — " + ward.problems); return; }

        String fill = ward.fillCodeAndRemark(0);
        boolean fillOk = fill.contains("Code=WD") && !fill.contains("(failed)");
        step(page, "Enter Code + Remark", "Enter the Code and Remark", "Code and Remark are entered", fill, fillOk ? "PASS" : "FAIL");
        if (!fillOk) { addSummary("Result", "FAILED — " + ward.problems); return; }

        String floor = ward.selectFloor();
        boolean floorOk = !floor.isEmpty();
        step(page, "Select Floor", "Select a Floor from the dropdown", "A Floor is selected", floorOk ? floor : "Problem — " + ward.problems, floorOk ? "PASS" : "FAIL");
        if (!floorOk) { addSummary("Result", "FAILED — " + ward.problems); return; }

        String toast = ward.submitAndGetToast();
        boolean ok = ward.ok() && ward.saveSucceeded();
        step(page, "Click Submit & success toast", "Click Submit; wait for the success toast", "'... saved successfully.' toast",
                ok ? toast : (toast.isEmpty() ? "No toast appeared" : "Save failed — server returned: \"" + toast
                        + "\" (known app defect: POST /api/ipd/masters/ward/save returns HTTP 500 for every submission — confirmed live, reproduced with 2 different Code/Remark/Floor combinations)"),
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : ward.searchByCode(ward.lastCode)) if (r[0].equalsIgnoreCase(ward.lastCode) && r[1].equalsIgnoreCase(ward.lastRemark)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Remark appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Ward Code", ward.lastCode);
        addSummary("Remark", ward.lastRemark);
        addSummary("Floor", floor);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : "Not confirmed (\"" + toast + "\") — known server defect");
    }
}
