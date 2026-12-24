package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Diagnosis Set</b>: Add, enter Code, Description and a diagnosis,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class DiagnosisSet extends MasterSaveFlow {

    public DiagnosisSet() { super("ApplicationConfig_Nursing_DiagnosisSet"); }

    public static void main(String[] args) {
        DiagnosisSet t = new DiagnosisSet();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Diagnosis Set", "Application Configuration > Nursing > Diagnosis Set",
                "Enter Code, Description and a diagnosis, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.DiagnosisSet screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.DiagnosisSet(page);
        if (!open(screen, "Nursing", "Diagnosis Set")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description and a diagnosis", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
