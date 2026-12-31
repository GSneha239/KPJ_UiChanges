package com.kpj.tests.ApplicationConfiguration_page.MRD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; MRD &gt; <b>Requested For Reason</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class RequestReasonMaster extends MasterSaveFlow {

    public RequestReasonMaster() { super("ApplicationConfig_MRD_Requested For Reason"); }

    public static void main(String[] args) {
        RequestReasonMaster t = new RequestReasonMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - MRD - Requested For Reason", "Application Configuration > MRD > Requested For Reason",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.MRD_page.RequestReasonMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.MRD_page.RequestReasonMaster(page);
        if (!open(screen, "MRD", "Requested For Reason")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
