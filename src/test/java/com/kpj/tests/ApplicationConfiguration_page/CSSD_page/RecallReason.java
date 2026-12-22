package com.kpj.tests.ApplicationConfiguration_page.CSSD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; CSSD Configuration &gt; <b>Recall Reason</b>: enter Code and Recall Reason,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class RecallReason extends MasterSaveFlow {

    public RecallReason() { super("ApplicationConfig_CSSD_RecallReason"); }

    public static void main(String[] args) {
        RecallReason t = new RecallReason();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - CSSD Configuration - Recall Reason", "Application Configuration > CSSD Configuration > Recall Reason",
                "Enter Code and Recall Reason, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.CSSD_page.RecallReason screen =
                new com.kpj.pages.ApplicationConfiguration_page.CSSD_page.RecallReason(page);
        if (!open(screen, "CSSD Configuration", "Recall Reason")) return;
        if (!fillAndSubmit(screen, "Code and Recall Reason", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
