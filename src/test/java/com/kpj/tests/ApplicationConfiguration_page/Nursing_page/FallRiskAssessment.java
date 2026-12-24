package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Assessment</b>: Add, enter Code, Remark, Assessment Type and an Assessment Parameter,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class FallRiskAssessment extends MasterSaveFlow {

    public FallRiskAssessment() { super("ApplicationConfig_Nursing_FallRiskAssessment"); }

    public static void main(String[] args) {
        FallRiskAssessment t = new FallRiskAssessment();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Assessment", "Application Configuration > Nursing > Assessment",
                "Enter Code, Remark, Assessment Type and an Assessment Parameter, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.FallRiskAssessment screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.FallRiskAssessment(page);
        if (!open(screen, "Nursing", "Assessment")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark, Assessment Type and an Assessment Parameter", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
