package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Custom Fields</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class CustomField extends MasterSaveFlow {

    public CustomField() { super("ApplicationConfig_Patient_CustomField"); }

    public static void main(String[] args) {
        CustomField t = new CustomField();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Custom Fields", "Application Configuration > Patient > Custom Fields",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.CustomField screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.CustomField(page);
        if (!open(screen, "Patient", "Custom Fields")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
