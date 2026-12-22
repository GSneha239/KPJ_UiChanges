package com.kpj.tests.ApplicationConfiguration_page.Ambulance_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named VehicleType — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Ambulance &gt; <b>Vehicle Type</b>.
 *
 * <ol>
 *   <li>Open the screen; read the existing Code/Description rows.</li>
 *   <li>Enter a new, unique <b>Code</b> + <b>Description</b> directly on the list page (there is no
 *       separate Add form on this redesigned screen).</li>
 *   <li>Click <b>Submit</b>; verify the success toast and that the row now appears in the list.</li>
 * </ol>
 *
 * <p>If the server rejects the pair as a duplicate, the next unused description is tried, up to three times.</p>
 *
 * <p>This test SAVES A REAL VEHICLE TYPE into the master on every run.</p>
 */
public class VehicleType extends DevHisBase {

    public VehicleType() { super("ApplicationConfig_Ambulance_VehicleType"); }

    public static void main(String[] args) {
        VehicleType t = new VehicleType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Ambulance - Vehicle Type", "Application Configuration > Ambulance > Vehicle Type",
                "Read the existing vehicle types; enter a new, unique Code + Description; Submit; verify the success toast. SAVES A REAL VEHICLE TYPE.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Ambulance_page.VehicleType vt =
                new com.kpj.pages.ApplicationConfiguration_page.Ambulance_page.VehicleType(page);

        boolean on = vt.navigateViaMenu();
        step(page, "Open Vehicle Type screen", "Click Application Configuration -> Ambulance -> Vehicle Type", "The Vehicle Type screen is shown",
                on ? "Opened " + vt.currentScreen() : "Did NOT reach the screen (" + vt.currentScreen() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Vehicle Type not reached"); return; }

        List<String[]> rows = vt.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the vehicle types already in the table", "Read the Vehicle Type table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " vehicle type(s) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing vehicle types could not be read"); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            fill = vt.fillCodeAndDescription(rows, attempt);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    vt.ok() ? fill : "Problem — " + vt.problems, vt.ok() ? "PASS" : "FAIL");
            if (!vt.ok()) { if (attempt != 0) step(page, "Enter Code + Description (retry)", "Enter the Code + Description", "Both fields are accepted", "Problem — " + vt.problems, "FAIL"); addSummary("Result", "FAILED — " + vt.problems); return; }

            toast = vt.submitAndGetToast();
            ok = vt.ok() && vt.saveSucceeded();
            if (!ok && vt.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The vehicle type is submitted", vt.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + vt.problems,
                vt.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : vt.searchByCode(vt.lastCode)) if (r[0].equalsIgnoreCase(vt.lastCode) && r[1].equalsIgnoreCase(vt.lastDescription)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing vehicle types before", String.valueOf(rows.size()));
        addSummary("Code / Description added", vt.lastCode + " / " + vt.lastDescription);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
