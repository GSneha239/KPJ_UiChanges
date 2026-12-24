package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Opthaladvice</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class OpthalAdvice extends MasterSaveFlow {

    public OpthalAdvice() { super("ApplicationConfig_Nursing_OpthalAdvice"); }

    public static void main(String[] args) {
        OpthalAdvice t = new OpthalAdvice();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Opthaladvice", "Application Configuration > Nursing > Opthaladvice",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.OpthalAdvice screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.OpthalAdvice(page);
        if (!open(screen, "Nursing", "Opthaladvice")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
