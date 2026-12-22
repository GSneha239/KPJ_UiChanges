package com.kpj.tests.ApplicationConfiguration_page.CSSD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; CSSD Configuration &gt; <b>Sterilization Type</b>: enter Code, Sterilization Type, Standard TAT and Alert Threshold,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class SterilizationType extends MasterSaveFlow {

    public SterilizationType() { super("ApplicationConfig_CSSD_SterilizationType"); }

    public static void main(String[] args) {
        SterilizationType t = new SterilizationType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - CSSD Configuration - Sterilization Type", "Application Configuration > CSSD Configuration > Sterilization Type",
                "Enter Code, Sterilization Type, Standard TAT and Alert Threshold, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.CSSD_page.SterilizationType screen =
                new com.kpj.pages.ApplicationConfiguration_page.CSSD_page.SterilizationType(page);
        if (!open(screen, "CSSD Configuration", "Sterilization Type")) return;
        if (!fillAndSubmit(screen, "Code, Sterilization Type, Standard TAT and Alert Threshold", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
