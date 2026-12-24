package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>CreditNoteCodePaymodeMaster</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class CreditNoteCodePaymode extends MasterSaveFlow {

    public CreditNoteCodePaymode() { super("ApplicationConfig_Patient_CreditNoteCodePaymode"); }

    public static void main(String[] args) {
        CreditNoteCodePaymode t = new CreditNoteCodePaymode();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - CreditNoteCodePaymodeMaster", "Application Configuration > Patient > CreditNoteCodePaymodeMaster",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.CreditNoteCodePaymode screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.CreditNoteCodePaymode(page);
        if (!open(screen, "Patient", "CreditNoteCodePaymodeMaster")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
