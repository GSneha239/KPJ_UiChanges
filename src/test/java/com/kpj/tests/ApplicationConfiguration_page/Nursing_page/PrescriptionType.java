package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Prescription Type</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class PrescriptionType extends MasterSaveFlow {

    public PrescriptionType() { super("ApplicationConfig_Nursing_PrescriptionType"); }

    public static void main(String[] args) {
        PrescriptionType t = new PrescriptionType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Prescription Type", "Application Configuration > Nursing > Prescription Type",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.PrescriptionType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.PrescriptionType(page);
        if (!open(screen, "Nursing", "Prescription Type")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
