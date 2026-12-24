package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Black List Reason</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class BlackListReason extends MasterSaveFlow {

    public BlackListReason() { super("ApplicationConfig_Patient_BlackListReason"); }

    public static void main(String[] args) {
        BlackListReason t = new BlackListReason();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Black List Reason", "Application Configuration > Patient > Black List Reason",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.BlackListReason screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.BlackListReason(page);
        if (!open(screen, "Patient", "Black List Reason")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
