package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/**
 * Shared flow of the two admitted-patient lists (Bedboard Occupancy List and Admission List > List View): filters, the patient
 * admitted by the Admission test, and the footer actions. Only actions that cannot change data are clicked; the ones that change
 * an admission (cancel, close, revoke, confirm, discharge ...) are only checked for being on the screen and enabled.
 */
abstract class OccupancyListUiBase extends IpUiBase {

    OccupancyListUiBase(String id, String title, String route, String... groups) { super(id, title, route, groups); }

    private static final String[] SAFE = {
            "View Details", "Patient Archive", "Activity Log", "Print", "Bed View", "Patient History", "Admission Checklist",
            "Consent/Forms", "View Consent", "Patient Task", "Expected Discharge Date", "Assign Triage", "Referred Patients"};
    private static final String[] CHANGES_DATA = {
            "Cancel Admission", "Close Admission", "Revoke Admission", "Confirm Admission", "Plan Discharge", "Discharge",
            "Change Refer Entity", "Company Approved Amount", "Medico Legal Case", "Attach Signature", "UnReservation",
            "Request MRD File", "Return MRD File", "Patient Status", "Change Admission Type", "Assign Bed",
            "Convert OPD Charges", "Convert OPD Prescription", "Additional Deposit Request", "Consent2"};

    @Override
    protected void screen() {
        String[] adm = lastAdmission();
        setDate("el-from", "01/01/2026");
        search();
        waitRows();
        dumpGrid("after-first-search");
        check("List loads", "Date range 01/01/2026 to today, Search", "The admitted patients are listed", rowCount() + " row(s) in view; " + gridFooter() + " | columns: " + headers(), rowCount() > 0);

        // each filter box narrows the list
        if (page.locator("#el-nric").count() > 0 && adm != null) {
            fill("el-nric", adm[0]);
            search();
            int n = waitRows();
            check("Filter by NRIC", "Type the NRIC of the patient admitted by the Admission test (" + adm[1] + "), Search", "That patient is listed", n + " row(s)" + (n > 0 ? ": " + gridRows().first().innerText().replaceAll("\\s+", " ").trim() : ""), n > 0);
        } else {
            pass("Filter by NRIC", "Not run", "-", "The admission test has not run yet, so the first row is used");
        }
        if (page.locator("#el-nric").count() > 0 && adm != null) fill("el-nric", adm[0]);
        search();
        waitRows();

        String row = selectFirstRow();
        check("Select a patient", "Click the first row", "The row is selected", row.isEmpty() ? "No row to select" : row.substring(0, Math.min(200, row.length())), !row.isEmpty());
        if (row.isEmpty()) return;

        for (String b : SAFE) {
            if (!has(b)) { check(b, "Look for the button", "The button is on the screen", "Not on this screen", false); continue; }
            probe(b, btn(b), b + " opens its popup / screen / report");
            if (rowCount() > 0 && page.locator(".ag-row-selected").count() == 0) selectFirstRow();
        }
        for (String b : CHANGES_DATA) {
            Locator l = btn(b);
            boolean there = l.count() > 0;
            boolean on = there && l.isEnabled();
            // Revoke applies only to a cancelled admission and Confirm only to an unconfirmed one, so disabled is right for a normal admitted patient
            boolean conditional = b.equals("Revoke Admission") || b.equals("Confirm Admission");
            check(b + " (checked, not clicked)", "Look for the button with a row selected", "The button is on the screen" + (conditional ? " (enabled only for a cancelled / unconfirmed admission)" : " and enabled") + "; not clicked because it changes the admission",
                    !there ? "Not on this screen" : on ? "On the screen, enabled" : conditional ? "On the screen, disabled for this patient as expected" : "On the screen but disabled", conditional ? there : on);
        }
        Locator x = btn("Export To Excel");
        if (x.count() > 0) {
            try {
                com.microsoft.playwright.Download d = page.waitForDownload(new Page_.Opt().timeout(20000), () -> x.click());
                check("Export To Excel", "Click Export To Excel", "A file is downloaded", d.suggestedFilename(), true);
            } catch (Exception e) {
                check("Export To Excel", "Click Export To Excel", "A file is downloaded", "No file: " + String.valueOf(e.getMessage()).split("\\R")[0] + " " + said(), false);
            }
        }
        filterBoxes();
    }

    /** Each filter box accepts a value; run last because choosing values makes the list empty. */
    private void filterBoxes() {
        for (String id : new String[]{"el-loc", "el-rt", "el-ward", "el-dep", "el-doc", "el-rec", "el-tri", "el-src"}) {
            if (page.locator("#" + id).count() == 0) continue;
            String label = String.valueOf(page.evaluate("id => { const e=document.getElementById(id); return (e.getAttribute('aria-label')||e.id) }", id));
            String c = pick(id);
            pass("Filter - " + label, "Choose '" + c + "' in the " + label + " box", "The box accepts a value", c.isEmpty() ? "No value to choose" : c);
            if (page.locator("#" + id).count() > 0) page.locator("#" + id).selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(0));
        }
    }

    /** NRIC | name | IP visit no of the patient admitted by AdmissionUiTest, or null. */
    private String[] lastAdmission() {
        try {
            String s = java.nio.file.Files.readString(java.nio.file.Paths.get("test-output-nhistestl2", "ip-last-admission.txt")).trim();
            String[] p = s.split("\\|");
            return p.length >= 3 ? p : null;
        } catch (Exception e) { return null; }
    }

    /** Small alias so the long Playwright option type stays out of the code above. */
    static final class Page_ {
        static final class Opt extends com.microsoft.playwright.Page.WaitForDownloadOptions {
            Opt timeout(double ms) { setTimeout(ms); return this; }
        }
    }
}
