package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>CaseType</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class CaseType extends MasterSaveFlow {

    public CaseType() { super("ApplicationConfig_Patient_CaseType"); }

    public static void main(String[] args) {
        CaseType t = new CaseType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - CaseType", "Application Configuration > Patient > CaseType",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.CaseType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.CaseType(page);
        if (!open(screen, "Patient", "CaseType")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
