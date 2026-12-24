package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Biohazard Category Master</b>: Add, enter Code, Remark, Applicability and a diagnosis,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class BiohazardCategoryMaster extends MasterSaveFlow {

    public BiohazardCategoryMaster() { super("ApplicationConfig_Nursing_BiohazardCategoryMaster"); }

    public static void main(String[] args) {
        BiohazardCategoryMaster t = new BiohazardCategoryMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Biohazard Category Master", "Application Configuration > Nursing > Biohazard Category Master",
                "Enter Code, Remark, Applicability and a diagnosis, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.BiohazardCategoryMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.BiohazardCategoryMaster(page);
        if (!open(screen, "Nursing", "Biohazard Category Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark, Applicability and a diagnosis", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
