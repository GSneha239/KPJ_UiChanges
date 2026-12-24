package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Qualification</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class Qualification extends MasterSaveFlow {

    public Qualification() { super("ApplicationConfig_Patient_Qualification"); }

    public static void main(String[] args) {
        Qualification t = new Qualification();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Qualification", "Application Configuration > Patient > Qualification",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.Qualification screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.Qualification(page);
        if (!open(screen, "Patient", "Qualification")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
