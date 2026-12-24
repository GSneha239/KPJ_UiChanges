package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Diagnosis Complexity Category</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class DiagnosisComplexityCategory extends MasterSaveFlow {

    public DiagnosisComplexityCategory() { super("ApplicationConfig_Nursing_DiagnosisComplexityCategory"); }

    public static void main(String[] args) {
        DiagnosisComplexityCategory t = new DiagnosisComplexityCategory();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Diagnosis Complexity Category", "Application Configuration > Nursing > Diagnosis Complexity Category",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.DiagnosisComplexityCategory screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.DiagnosisComplexityCategory(page);
        if (!open(screen, "Nursing", "Diagnosis Complexity Category")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
