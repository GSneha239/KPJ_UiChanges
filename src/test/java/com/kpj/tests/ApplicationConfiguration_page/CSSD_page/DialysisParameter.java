package com.kpj.tests.ApplicationConfiguration_page.CSSD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Dialysis Configuration &gt; <b>Dialysis Parameter</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class DialysisParameter extends MasterSaveFlow {

    public DialysisParameter() { super("ApplicationConfig_Dialysis_DialysisParameter"); }

    public static void main(String[] args) {
        DialysisParameter t = new DialysisParameter();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Dialysis Configuration - Dialysis Parameter", "Application Configuration > Dialysis Configuration > Dialysis Parameter",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.CSSD_page.DialysisParameter screen =
                new com.kpj.pages.ApplicationConfiguration_page.CSSD_page.DialysisParameter(page);
        if (!open(screen, "Dialysis Configuration", "Dialysis Parameter")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
