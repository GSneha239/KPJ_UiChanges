package com.kpj.tests.AncillaryServices_page.MRD_page;

import com.kpj.tests.ModuleFlow;

import java.util.List;

/** Ancillary Services &gt; MRD &gt; Patient Merge: prepares a merge up to the last click, then cancels it. Nothing is merged. */
public class PatientMerge extends ModuleFlow {

    private static final String KEEP = System.getProperty("mrn", "ED000469");

    public PatientMerge() { super("MRD_PatientMerge"); }

    public static void main(String[] args) { PatientMerge t = new PatientMerge(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Ancillary Services - MRD - Patient Merge", "Ancillary Services > MRD > Patient Merge",
                "Find the patient to keep, add a second patient to the Patient List, enter the reason, then Cancel. Merge is not clicked, because it joins two patient records permanently.");
        signIn();
        com.kpj.pages.AncillaryServices_page.MRD_page.PatientMerge merge = new com.kpj.pages.AncillaryServices_page.MRD_page.PatientMerge(page);
        if (!open(merge)) return;

        if (!check(merge, "Search the patient to keep", "Enter MRN " + KEEP + " and click Find Patient", "The patient details are shown", merge.findPatientToKeep(KEEP), "Patient " + KEEP + " is shown", "The patient was not found.")) return;

        List<String> patients = merge.searchPatients("a");
        patients.remove(KEEP);
        if (!check(merge, "Search the patient to merge", "Click Search Patient and search for patients without a visit in progress", "Patients are listed", !patients.isEmpty(), patients.size() + " patients listed", "No patient was listed.")) return;

        String added = "", refused = "";
        for (String mrn : patients) {
            String message = merge.addDuplicate(mrn);
            if (message.isEmpty()) { added = mrn; break; }
            refused += " " + mrn + ": \"" + message + "\"";
        }
        if (!check(merge, "Verify the patient is in the Patient List table", "Enter the MRN, click Find Patient and Add", "The patient is listed in the table", !added.isEmpty(),
                "Found in the table: " + merge.listed(added), "None of the patients could be added." + refused)) return;

        String reason = merge.enterReason();
        check(merge, "Enter the reason and remark", "Select a reason and enter a remark", "The details are entered", merge.ok(), reason, "The details could not be entered.");
        step(page, "Click Merge", "Not clicked by the test", "The two patient records are joined", "Not done on purpose: merging joins two patient records permanently and cannot be undone. Please check this click by hand with two test patients.", "MANUAL");

        boolean cleared = merge.cancel(added);
        check(merge, "Click Cancel", "Click Cancel", "The form and the Patient List table are cleared", cleared, "The form and the table are empty; nothing was merged", "The form was not cleared.");
        addSummary("Patients", "keep " + KEEP + ", added " + added);
        addSummary("Result", cleared ? "The merge was prepared and cancelled; nothing was merged" : "FAILED — Cancel did not clear the form");
    }
}
