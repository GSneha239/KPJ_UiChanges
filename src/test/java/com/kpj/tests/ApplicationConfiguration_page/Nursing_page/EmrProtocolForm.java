package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>EMR Protocol Form</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class EmrProtocolForm extends MasterSaveFlow {

    public EmrProtocolForm() { super("ApplicationConfig_Nursing_EmrProtocolForm"); }

    public static void main(String[] args) {
        EmrProtocolForm t = new EmrProtocolForm();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - EMR Protocol Form", "Application Configuration > Nursing > EMR Protocol Form",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.EmrProtocolForm screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.EmrProtocolForm(page);
        if (!open(screen, "Nursing", "EMR Protocol Form")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
