package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Patient Type</b>: Add, enter Code, Description and Concession Template,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class PatientType extends MasterSaveFlow {

    public PatientType() { super("ApplicationConfig_Patient_Patient Source"); }

    public static void main(String[] args) {
        PatientType t = new PatientType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Patient Source", "Application Configuration > Patient > Patient Source",
                "Enter Code, Description and Concession Template, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.PatientType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.PatientType(page);
        if (!open(screen, "Patient", "Patient Type")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description and Concession Template", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
