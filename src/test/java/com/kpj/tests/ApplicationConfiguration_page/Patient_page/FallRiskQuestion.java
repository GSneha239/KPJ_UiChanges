package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Questions for Fall Risk Master</b>: Add, enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class FallRiskQuestion extends MasterSaveFlow {

    public FallRiskQuestion() { super("ApplicationConfig_Patient_Questions for Fall Risk Master"); }

    public static void main(String[] args) {
        FallRiskQuestion t = new FallRiskQuestion();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Questions for Fall Risk Master", "Application Configuration > Patient > Questions for Fall Risk Master",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.FallRiskQuestion screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.FallRiskQuestion(page);
        if (!open(screen, "Patient", "Questions for Fall Risk Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
