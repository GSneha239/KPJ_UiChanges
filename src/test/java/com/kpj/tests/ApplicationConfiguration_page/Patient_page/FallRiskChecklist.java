package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Fall Risk Checklist Master</b>: Add, enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class FallRiskChecklist extends MasterSaveFlow {

    public FallRiskChecklist() { super("ApplicationConfig_Patient_Fall Risk Checklist Master"); }

    public static void main(String[] args) {
        FallRiskChecklist t = new FallRiskChecklist();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Fall Risk Checklist Master", "Application Configuration > Patient > Fall Risk Checklist Master",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.FallRiskChecklist screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.FallRiskChecklist(page);
        if (!open(screen, "Patient", "Fall Risk Checklist Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
