package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Patient Vital</b>: Add, enter Code, Remark, Default, Min and Max Value,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class PatientVital extends MasterSaveFlow {

    public PatientVital() { super("ApplicationConfig_Nursing_Patient Vital Master"); }

    public static void main(String[] args) {
        PatientVital t = new PatientVital();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Patient Vital Master", "Application Configuration > Nursing > Patient Vital Master",
                "Enter Code, Remark, Default, Min and Max Value, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.PatientVital screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.PatientVital(page);
        if (!open(screen, "Nursing", "Patient Vital")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark, Default, Min and Max Value", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
