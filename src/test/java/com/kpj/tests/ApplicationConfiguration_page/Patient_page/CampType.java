package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Camp Type</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class CampType extends MasterSaveFlow {

    public CampType() { super("ApplicationConfig_Patient_CampType"); }

    public static void main(String[] args) {
        CampType t = new CampType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Camp Type", "Application Configuration > Patient > Camp Type",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.CampType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.CampType(page);
        if (!open(screen, "Patient", "Camp Type")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
