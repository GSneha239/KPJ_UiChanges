package com.kpj.tests.ApplicationConfiguration_page.CSSD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Dialysis Configuration &gt; <b>Dialysis Access</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class DialysisAccess extends MasterSaveFlow {

    public DialysisAccess() { super("ApplicationConfiguration_Dialysis_DialysisAccess"); }

    public static void main(String[] args) {
        DialysisAccess t = new DialysisAccess();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Dialysis Configuration - Dialysis Access", "Application Configuration > Dialysis Configuration > Dialysis Access",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.CSSD_page.DialysisAccess screen =
                new com.kpj.pages.ApplicationConfiguration_page.CSSD_page.DialysisAccess(page);
        if (!open(screen, "Dialysis Configuration", "Dialysis Access")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
