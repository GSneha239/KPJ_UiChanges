package com.kpj.tests.ApplicationConfiguration_page.CSSD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Dialysis Configuration &gt; <b>Dialysis Measure</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class DialysisMeasure extends MasterSaveFlow {

    public DialysisMeasure() { super("ApplicationConfig_Dialysis_DialysisMeasure"); }

    public static void main(String[] args) {
        DialysisMeasure t = new DialysisMeasure();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Dialysis Configuration - Dialysis Measure", "Application Configuration > Dialysis Configuration > Dialysis Measure",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.CSSD_page.DialysisMeasure screen =
                new com.kpj.pages.ApplicationConfiguration_page.CSSD_page.DialysisMeasure(page);
        if (!open(screen, "Dialysis Configuration", "Dialysis Measure")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
