package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>CreditNoteReasonMaster</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class CreditNoteReasonMaster extends MasterSaveFlow {

    public CreditNoteReasonMaster() { super("ApplicationConfig_Patient_CreditNoteReasonMaster"); }

    public static void main(String[] args) {
        CreditNoteReasonMaster t = new CreditNoteReasonMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - CreditNoteReasonMaster", "Application Configuration > Patient > CreditNoteReasonMaster",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.CreditNoteReasonMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.CreditNoteReasonMaster(page);
        if (!open(screen, "Patient", "CreditNoteReasonMaster")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
