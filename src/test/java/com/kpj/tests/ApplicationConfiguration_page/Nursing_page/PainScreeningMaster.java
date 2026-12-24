package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Pain Screening Master</b>: Add, enter Code, Remark, Category, Scale and Description,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class PainScreeningMaster extends MasterSaveFlow {

    public PainScreeningMaster() { super("ApplicationConfig_Nursing_PainScreeningMaster"); }

    public static void main(String[] args) {
        PainScreeningMaster t = new PainScreeningMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Pain Screening Master", "Application Configuration > Nursing > Pain Screening Master",
                "Enter Code, Remark, Category, Scale and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.PainScreeningMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.PainScreeningMaster(page);
        if (!open(screen, "Nursing", "Pain Screening Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark, Category, Scale and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
