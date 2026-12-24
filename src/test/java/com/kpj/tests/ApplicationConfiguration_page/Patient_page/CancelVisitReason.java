package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>CancelVisitReason</b>: Add, enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class CancelVisitReason extends MasterSaveFlow {

    public CancelVisitReason() { super("ApplicationConfig_Patient_CancelVisitReason"); }

    public static void main(String[] args) {
        CancelVisitReason t = new CancelVisitReason();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - CancelVisitReason", "Application Configuration > Patient > CancelVisitReason",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.CancelVisitReason screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.CancelVisitReason(page);
        if (!open(screen, "Patient", "CancelVisitReason")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
