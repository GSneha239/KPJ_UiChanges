package com.kpj.tests.AncillaryServices_page.MRD_page;

import com.kpj.tests.ModuleFlow;

/** Ancillary Services &gt; MRD &gt; ICD Entry: changes the primary diagnosis of a test patient's visit and searches it again. */
public class ICDEntry extends ModuleFlow {

    private static final String MRN = System.getProperty("mrn", "ED000469");

    public ICDEntry() { super("AncillaryServices_MRD_ICDEntry"); }

    public static void main(String[] args) { ICDEntry t = new ICDEntry(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Ancillary Services - MRD - ICD Entry", "Ancillary Services > MRD > ICD Entry",
                "Search the visits of a test patient, select a different primary diagnosis, save, then search the visit again and check the diagnosis.");
        signIn();
        com.kpj.pages.AncillaryServices_page.MRD_page.ICDEntry icd = new com.kpj.pages.AncillaryServices_page.MRD_page.ICDEntry(page);
        if (!open(icd)) return;
        if (!check(icd, "Search the patient's visits", "Click All, select Select Date, enter Discharge From Date and To Date with a 1 year range, enter MRN " + MRN + " and click Search", "The visits are listed", icd.searchVisits(MRN), "Visits of " + MRN + " are listed for " + icd.lastDates, "The visits were not listed.")) return;

        String visit = icd.visitNumber(), before = icd.primaryDiagnosis(), chosen = icd.changePrimaryDiagnosis();
        if (!check(icd, "Select the Primary ICD", "Select visit " + visit + " and select a diagnosis from the ICD list", "The diagnosis is shown in the visit", icd.ok(),
                "Primary ICD changed from \"" + before + "\" to \"" + chosen + "\"", "The diagnosis could not be selected.")) return;
        icd.saveVisits();
        if (!saved(icd, "Verify success toast message", "Click Save; read the message shown")) return;

        icd.clear();
        String stored = icd.searchVisits(MRN) ? icd.primaryDiagnosis() : "";
        boolean same = check(icd, "Verify entered data is stored in the table", "Click Clear and search the same 1 year and MRN " + MRN + " again", "The visit shows the diagnosis saved", chosen.equals(stored),
                "Found in the table: visit " + visit + ", Primary ICD " + stored, "The visit shows \"" + stored + "\" instead of \"" + chosen + "\".");
        addSummary("Patient / visit", MRN + " / " + visit);
        if (same) addSummary("Result", "Saved and found in the table");
    }
}
