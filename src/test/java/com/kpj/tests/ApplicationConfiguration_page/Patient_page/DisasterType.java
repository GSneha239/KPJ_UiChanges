package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Disaster Type</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class DisasterType extends MasterSaveFlow {

    public DisasterType() { super("ApplicationConfig_Patient_DisasterType"); }

    public static void main(String[] args) {
        DisasterType t = new DisasterType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Disaster Type", "Application Configuration > Patient > Disaster Type",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.DisasterType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.DisasterType(page);
        if (!open(screen, "Patient", "Disaster Type")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
