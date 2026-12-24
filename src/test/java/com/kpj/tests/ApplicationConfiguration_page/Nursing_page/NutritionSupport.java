package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Nutrition Support</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class NutritionSupport extends MasterSaveFlow {

    public NutritionSupport() { super("ApplicationConfig_Nursing_NutritionSupport"); }

    public static void main(String[] args) {
        NutritionSupport t = new NutritionSupport();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Nutrition Support", "Application Configuration > Nursing > Nutrition Support",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.NutritionSupport screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.NutritionSupport(page);
        if (!open(screen, "Nursing", "Nutrition Support")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
