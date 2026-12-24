package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Dosage Master</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class DosageMaster extends MasterSaveFlow {

    public DosageMaster() { super("ApplicationConfig_Nursing_DosageMaster"); }

    public static void main(String[] args) {
        DosageMaster t = new DosageMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Dosage Master", "Application Configuration > Nursing > Dosage Master",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.DosageMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.DosageMaster(page);
        if (!open(screen, "Nursing", "Dosage Master")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
