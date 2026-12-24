package com.kpj.tests.ApplicationConfiguration_page.MRD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; MRD &gt; <b>Rack Master</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class RackMaster extends MasterSaveFlow {

    public RackMaster() { super("ApplicationConfig_MRD_RackMaster"); }

    public static void main(String[] args) {
        RackMaster t = new RackMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - MRD - Rack Master", "Application Configuration > MRD > Rack Master",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.MRD_page.RackMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.MRD_page.RackMaster(page);
        if (!open(screen, "MRD", "Rack Master")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
