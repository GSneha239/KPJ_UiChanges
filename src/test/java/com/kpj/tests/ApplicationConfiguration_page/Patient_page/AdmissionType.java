package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Admission Type</b>: Add, enter Admission Type and Location,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class AdmissionType extends MasterSaveFlow {

    public AdmissionType() { super("ApplicationConfig_Patient_AdmissionType"); }

    public static void main(String[] args) {
        AdmissionType t = new AdmissionType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Admission Type", "Application Configuration > Patient > Admission Type",
                "Enter Admission Type and Location, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.AdmissionType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.AdmissionType(page);
        if (!open(screen, "Patient", "Admission Type")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Admission Type and Location", screen::fillDetails)) return;
        verifyStored(screen, "Search the entered Admission Type in the table's search box");
    }
}
