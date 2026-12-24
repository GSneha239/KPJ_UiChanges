package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Patient Category</b>: Add, enter Code, Description and Pricing Policy,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class PatientCategory extends MasterSaveFlow {

    public PatientCategory() { super("ApplicationConfig_Patient_PatientCategory"); }

    public static void main(String[] args) {
        PatientCategory t = new PatientCategory();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Patient Category", "Application Configuration > Patient > Patient Category",
                "Enter Code, Description and Pricing Policy, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.PatientCategory screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.PatientCategory(page);
        if (!open(screen, "Patient", "Patient Category")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description and Pricing Policy", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
