package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Assessment Type</b>: Add, enter Code, Remark and Interpretation,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class FallRiskAssessmentType extends MasterSaveFlow {

    public FallRiskAssessmentType() { super("ApplicationConfig_Nursing_FallRiskAssessmentType"); }

    public static void main(String[] args) {
        FallRiskAssessmentType t = new FallRiskAssessmentType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Assessment Type", "Application Configuration > Nursing > Assessment Type",
                "Enter Code, Remark and Interpretation, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.FallRiskAssessmentType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.FallRiskAssessmentType(page);
        if (!open(screen, "Nursing", "Assessment Type")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark and Interpretation", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
