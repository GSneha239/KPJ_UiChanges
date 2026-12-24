package com.kpj.tests.ApplicationConfiguration_page.MRD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; MRD &gt; <b>Discard Reason Master</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class DiscardReasonMaster extends MasterSaveFlow {

    public DiscardReasonMaster() { super("ApplicationConfig_MRD_DiscardReasonMaster"); }

    public static void main(String[] args) {
        DiscardReasonMaster t = new DiscardReasonMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - MRD - Discard Reason Master", "Application Configuration > MRD > Discard Reason Master",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.MRD_page.DiscardReasonMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.MRD_page.DiscardReasonMaster(page);
        if (!open(screen, "MRD", "Discard Reason Master")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
