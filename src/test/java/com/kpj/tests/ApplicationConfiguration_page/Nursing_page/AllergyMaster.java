package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Allergy</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class AllergyMaster extends MasterSaveFlow {

    public AllergyMaster() { super("ApplicationConfig_Nursing_Allergy"); }

    public static void main(String[] args) {
        AllergyMaster t = new AllergyMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Allergy", "Application Configuration > Nursing > Allergy",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.AllergyMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.AllergyMaster(page);
        if (!open(screen, "Nursing", "Allergy")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
