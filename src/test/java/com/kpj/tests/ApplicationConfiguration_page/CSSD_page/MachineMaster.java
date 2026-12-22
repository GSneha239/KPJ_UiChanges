package com.kpj.tests.ApplicationConfiguration_page.CSSD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; CSSD Configuration &gt; <b>Machine Master</b>: Add, enter the machine details,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class MachineMaster extends MasterSaveFlow {

    public MachineMaster() { super("ApplicationConfig_CSSD_MachineMaster"); }

    public static void main(String[] args) {
        MachineMaster t = new MachineMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - CSSD Configuration - Machine Master", "Application Configuration > CSSD Configuration > Machine Master",
                "Enter the machine details, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.CSSD_page.MachineMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.CSSD_page.MachineMaster(page);
        if (!open(screen, "CSSD Configuration", "Machine Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "the machine details", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
