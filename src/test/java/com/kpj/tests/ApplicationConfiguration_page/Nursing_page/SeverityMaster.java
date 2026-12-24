package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Severity</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class SeverityMaster extends MasterSaveFlow {

    public SeverityMaster() { super("ApplicationConfig_Nursing_Severity"); }

    public static void main(String[] args) {
        SeverityMaster t = new SeverityMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Severity", "Application Configuration > Nursing > Severity",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.SeverityMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.SeverityMaster(page);
        if (!open(screen, "Nursing", "Severity")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
