package com.kpj.tests.ApplicationConfiguration_page.MRD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; MRD &gt; <b>MRD Patient Type</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class MRDPatientType extends MasterSaveFlow {

    public MRDPatientType() { super("ApplicationConfig_MRD_MRDPatientType"); }

    public static void main(String[] args) {
        MRDPatientType t = new MRDPatientType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - MRD - MRD Patient Type", "Application Configuration > MRD > MRD Patient Type",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.MRD_page.MRDPatientType screen =
                new com.kpj.pages.ApplicationConfiguration_page.MRD_page.MRDPatientType(page);
        if (!open(screen, "MRD", "MRD Patient Type")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
