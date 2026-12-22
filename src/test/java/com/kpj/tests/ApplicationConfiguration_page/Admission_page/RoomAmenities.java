package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named RoomAmenities — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>Room Amenities</b>.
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
 * <p>This test SAVES A REAL ROOM AMENITY into the master on every run; it stays (it can only be made
 * inactive, which this test does not do).</p>
 */
public class RoomAmenities extends DevHisBase {

    public RoomAmenities() { super("ApplicationConfig_Admission_RoomAmenities"); }

    public static void main(String[] args) {
        RoomAmenities t = new RoomAmenities();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - Room Amenities", "Application Configuration > Admission > Room Amenities",
                "Read the existing room amenities; enter a new, unique Code + Description; Submit; verify the success toast. SAVES A REAL ROOM AMENITY.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.RoomAmenities ra =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.RoomAmenities(page);

        boolean on = ra.navigateViaMenu();
        step(page, "Open Room Amenities screen", "Click Application Configuration -> Room Amenities", "The Room Amenities screen is shown",
                on ? "Opened " + ra.currentScreen() : "Did NOT reach the screen (" + ra.currentScreen() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Room Amenities not reached"); return; }

        List<String[]> rows = ra.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the amenities already in the table", "Read the Room Amenities table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " amenity(ies) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing amenities could not be read"); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            fill = ra.fillCodeAndDescription(rows, attempt);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    ra.ok() ? fill : "Problem — " + ra.problems, ra.ok() ? "PASS" : "FAIL");
            if (!ra.ok()) { if (attempt != 0) step(page, "Enter Code + Description (retry)", "Enter the Code + Description", "Both fields are accepted", "Problem — " + ra.problems, "FAIL"); addSummary("Result", "FAILED — " + ra.problems); return; }

            toast = ra.submitAndGetToast();
            ok = ra.ok() && ra.saveSucceeded();
            if (!ok && ra.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The amenity is submitted", ra.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + ra.problems,
                ra.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : ra.searchByCode(ra.lastCode)) if (r[0].equalsIgnoreCase(ra.lastCode) && r[1].equalsIgnoreCase(ra.lastDescription)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }

        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing amenities before", String.valueOf(rows.size()));
        addSummary("Code / Description added", ra.lastCode + " / " + ra.lastDescription);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
