package com.kpj.tests.ApplicationConfiguration_page.CSSD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Dialysis Configuration &gt; <b>Dialysis Type</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class DialysisType extends MasterSaveFlow {

    public DialysisType() { super("ApplicationConfig_Dialysis_DialysisType"); }

    public static void main(String[] args) {
        DialysisType t = new DialysisType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Dialysis Configuration - Dialysis Type", "Application Configuration > Dialysis Configuration > Dialysis Type",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.CSSD_page.DialysisType screen =
                new com.kpj.pages.ApplicationConfiguration_page.CSSD_page.DialysisType(page);
        if (!open(screen, "Dialysis Configuration", "Dialysis Type")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
