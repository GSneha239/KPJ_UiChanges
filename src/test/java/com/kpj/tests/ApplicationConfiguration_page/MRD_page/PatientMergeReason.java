package com.kpj.tests.ApplicationConfiguration_page.MRD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; MRD &gt; <b>Patient Merge Reason</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class PatientMergeReason extends MasterSaveFlow {

    public PatientMergeReason() { super("ApplicationConfig_MRD_PatientMergeReason"); }

    public static void main(String[] args) {
        PatientMergeReason t = new PatientMergeReason();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - MRD - Patient Merge Reason", "Application Configuration > MRD > Patient Merge Reason",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.MRD_page.PatientMergeReason screen =
                new com.kpj.pages.ApplicationConfiguration_page.MRD_page.PatientMergeReason(page);
        if (!open(screen, "MRD", "Patient Merge Reason")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
