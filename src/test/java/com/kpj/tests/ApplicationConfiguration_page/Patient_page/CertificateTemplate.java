package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Certificate Template</b>: Add, enter Code, Description, Certificate Template and a Field,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class CertificateTemplate extends MasterSaveFlow {

    public CertificateTemplate() { super("ApplicationConfig_Patient_CertificateTemplate"); }

    public static void main(String[] args) {
        CertificateTemplate t = new CertificateTemplate();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Certificate Template", "Application Configuration > Patient > Certificate Template",
                "Enter Code, Description, Certificate Template and a Field, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.CertificateTemplate screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.CertificateTemplate(page);
        if (!open(screen, "Patient", "Certificate Template")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description, Certificate Template and a Field", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
