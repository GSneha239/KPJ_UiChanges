package com.kpj.tests.ApplicationConfiguration_page.MRD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; MRD &gt; <b>Allocation Location Master</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class AllocationLocationMaster extends MasterSaveFlow {

    public AllocationLocationMaster() { super("ApplicationConfig_MRD_AllocationLocationMaster"); }

    public static void main(String[] args) {
        AllocationLocationMaster t = new AllocationLocationMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - MRD - Allocation Location Master", "Application Configuration > MRD > Allocation Location Master",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.MRD_page.AllocationLocationMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.MRD_page.AllocationLocationMaster(page);
        if (!open(screen, "MRD", "Allocation Location Master")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
