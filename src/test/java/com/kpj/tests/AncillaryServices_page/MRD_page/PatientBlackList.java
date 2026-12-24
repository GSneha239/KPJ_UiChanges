package com.kpj.tests.AncillaryServices_page.MRD_page;

import com.kpj.tests.ModuleFlow;

/** Ancillary Services &gt; MRD &gt; Patient Black List: black-lists a test patient, finds the record, then unblocks the patient again. */
public class PatientBlackList extends ModuleFlow {

    private static final String MRN = System.getProperty("mrn", "ED000469");

    public PatientBlackList() { super("AncillaryServices_MRD_PatientBlackList"); }

    public static void main(String[] args) { PatientBlackList t = new PatientBlackList(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Ancillary Services - MRD - Patient Black List", "Ancillary Services > MRD > Patient Black List",
                "Black-list a test patient, find the record in the table, check the saved remark, then unblock the patient.");
        signIn();
        com.kpj.pages.AncillaryServices_page.MRD_page.PatientBlackList list = new com.kpj.pages.AncillaryServices_page.MRD_page.PatientBlackList(page);
        list.useHospitalTime();
        if (!open(list)) return;

        // an interrupted earlier run can leave the patient black-listed
        if (isYes(list.blacklistedColumn(MRN))) { list.editAndReadRemark(); list.unblock("Left by an earlier test run"); if (!list.reopen()) return; }
        list.searchInTable("");

        String remark = "Automation " + (System.currentTimeMillis() / 100) % 10000000;
        String entered = list.fill(MRN, remark);
        if (!check(list, "Enter the black list details", "Find the patient by MRN and enter all details", "All details are entered", list.ok(), entered, "The details could not be entered.")) return;
        list.submit();
        if (!saved(list, "Verify success toast message", "Click Submit; read the message shown")) return;

        String row = list.find(MRN), flag = list.blacklistedColumn(MRN);
        boolean found = check(list, "Verify entered data is stored in the table", "Search MRN " + MRN + " in the table's search box", "The patient is listed as blacklisted", isYes(flag),
                "Found in the table: " + row, row.isEmpty() ? "The patient was not found in the table." : "The Blacklisted column shows \"" + flag + "\": " + row + ".");
        if (!found) {
            // never leave the test patient blocked
            if (list.reopen() && isYes(list.blacklistedColumn(MRN))) { list.editAndReadRemark(); list.unblock("Automation check finished"); }
            return;
        }

        list.searchInTable("");
        String searched = list.searchLastYear(MRN);
        boolean byDate = check(list, "Search with a 1 year date range", "Enter 1 year (" + list.lastDates + ") and MRN " + MRN + " and click Search", "Only this patient is listed", !searched.isEmpty(), "Found in the table: " + searched, "The patient was not found with the date range.");
        if (!byDate) { if (!list.reopen()) return; list.find(MRN); }

        String stored = list.editAndReadRemark();
        boolean same = check(list, "Verify the saved remark", "Click Edit on the record", "The remark entered is shown", remark.equals(stored), "Blacklist Remark: " + stored, "The remark shown is \"" + stored + "\" instead of \"" + remark + "\".");

        list.unblock("Automation check finished");
        if (!saved(list, "Unblock the patient", "Clear Patient Blacklist, enter the Unblocked Reason and click Submit; read the message shown")) return;
        String after = list.reopen() ? list.blacklistedColumn(MRN) : "";
        boolean gone = check(list, "Verify the patient is unblocked", "Open the screen again and search MRN " + MRN + " in the table's search box", "The patient is not blacklisted any more", list.ok() && !isYes(after),
                after.isEmpty() ? "The patient is no longer listed" : "The Blacklisted column shows " + after, "The Blacklisted column still shows \"" + after + "\".");
        addSummary("Patient", MRN);
        if (same && gone && byDate) addSummary("Result", "Saved, found in the table and unblocked again");
    }

    private static boolean isYes(String value) { return value.toLowerCase().matches("yes|true|y|blacklisted"); }
}
