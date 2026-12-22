package com.kpj.tests.ApplicationConfiguration_page.Admission_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named BedSideAmenities — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Admission &gt; <b>Bed Side Amenities</b> (the menu item itself is now
 * named "Bed Side Attachments" in the redesigned UI, but the screen is still Bed Side Amenities).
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
 * <p>This test SAVES A REAL AMENITY into the master on every run; it stays (it can only be made inactive, which
 * this test does not do).</p>
 */
public class BedSideAmenities extends DevHisBase {

    public BedSideAmenities() { super("ApplicationConfig_Admission_BedSideAmenities"); }

    public static void main(String[] args) {
        BedSideAmenities t = new BedSideAmenities();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Admission - Bed Side Amenities", "Application Configuration > Admission > Bed Side Amenities",
                "Read the existing amenities; enter a new, unique Code + Description; Submit; verify the success toast. SAVES A REAL AMENITY.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Admission_page.BedSideAmenities bsa =
                new com.kpj.pages.ApplicationConfiguration_page.Admission_page.BedSideAmenities(page);

        boolean on = bsa.navigateViaMenu();
        step(page, "Open Bed Side Amenities screen", "Click Application Configuration -> Bed Side Amenities", "The Bed Side Amenities screen is shown",
                on ? "Opened " + bsa.currentScreen() : "Did NOT reach the screen (" + bsa.currentScreen() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Bed Side Amenities not reached"); return; }

        List<String[]> rows = bsa.awaitExisting();
        boolean haveList = !rows.isEmpty();
        step(page, "Read the amenities already in the table", "Read the Bed Side Amenities table", "The existing codes and descriptions are known",
                haveList ? rows.size() + " amenity(ies) exist" : "The table listed no rows", haveList ? "PASS" : "FAIL");
        if (!haveList) { addSummary("Result", "FAILED — the existing amenities could not be read"); return; }

        String toast = "";
        boolean ok = false;
        String fill = "", tried = "";
        for (int attempt = 0; attempt < 3 && !ok; attempt++) {
            fill = bsa.fillCodeAndDescription(rows, attempt);
            if (attempt == 0) step(page, "Enter Code + Description", "Enter a unique Code and Description", "Both fields are accepted",
                    bsa.ok() ? fill : "Problem — " + bsa.problems, bsa.ok() ? "PASS" : "FAIL");
            if (!bsa.ok()) { if (attempt != 0) step(page, "Enter Code + Description (retry)", "Enter the Code + Description", "Both fields are accepted", "Problem — " + bsa.problems, "FAIL"); addSummary("Result", "FAILED — " + bsa.problems); return; }

            toast = bsa.submitAndGetToast();
            ok = bsa.ok() && bsa.saveSucceeded();
            if (!ok && bsa.rejectedAsDuplicate() && attempt < 2) {
                tried += (tried.isEmpty() ? "" : "; ") + fill + " was rejected (\"" + toast + "\")";
                continue;
            }
            if (!ok) break;
        }
        step(page, "Click Submit", "Click Submit", "The amenity is submitted", bsa.problems.isEmpty() ? "Submit clicked" + (tried.isEmpty() ? "" : " — earlier attempt(s): " + tried) : "Problem — " + bsa.problems,
                bsa.problems.isEmpty() ? "PASS" : "FAIL");

        step(page, "Verify success toast message", "Read the toast shown after Submit", "A success toast appears",
                ok ? "PASSES because the toast is a success message: \"" + toast + "\""
                   : toast.isEmpty() ? "FAILS because no toast appeared" : "FAILS because the toast is not a success message: \"" + toast + "\"",
                ok ? "PASS" : "FAIL");

        String listed = "";
        if (ok) {
            long end = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < end && listed.isEmpty()) {
                for (String[] r : bsa.searchByCode(bsa.lastCode)) if (r[0].equalsIgnoreCase(bsa.lastCode) && r[1].equalsIgnoreCase(bsa.lastDescription)) listed = r[0] + " = " + r[1];
                if (listed.isEmpty()) page.waitForTimeout(500);
            }
        }
        boolean stored = ok && !listed.isEmpty();
        step(page, "Verify entered data is stored", "Search the entered Code in the table's own Code filter", "The newly added Code + Description appears as a row",
                ok ? (stored ? "Confirmed in the table: " + listed : "The new row was NOT found in the table after the success toast") : "Skipped — the save itself did not succeed",
                ok ? (stored ? "PASS" : "FAIL") : "SKIP");

        addSummary("Existing amenities before", String.valueOf(rows.size()));
        addSummary("Code / Description added", bsa.lastCode + " / " + bsa.lastDescription);
        addSummary("In the list afterwards", listed.isEmpty() ? "(not found)" : listed);
        addSummary("Result", ok ? toast : (toast.isEmpty() ? "Not confirmed" : toast));
    }
}
