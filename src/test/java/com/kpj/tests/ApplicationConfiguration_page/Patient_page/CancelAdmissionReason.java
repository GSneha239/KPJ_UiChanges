package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Cancel Admission</b>: Add, enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class CancelAdmissionReason extends MasterSaveFlow {

    public CancelAdmissionReason() { super("ApplicationConfig_Patient_CancelAdmissionReason"); }

    public static void main(String[] args) {
        CancelAdmissionReason t = new CancelAdmissionReason();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Cancel Admission", "Application Configuration > Patient > Cancel Admission",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.CancelAdmissionReason screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.CancelAdmissionReason(page);
        if (!open(screen, "Patient", "Cancel Admission")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
