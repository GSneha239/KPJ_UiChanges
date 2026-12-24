package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Nursing Prog Note</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class NursingProgNote extends MasterSaveFlow {

    public NursingProgNote() { super("ApplicationConfig_Nursing_NursingProgNote"); }

    public static void main(String[] args) {
        NursingProgNote t = new NursingProgNote();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Nursing Prog Note", "Application Configuration > Nursing > Nursing Prog Note",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.NursingProgNote screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.NursingProgNote(page);
        if (!open(screen, "Nursing", "Nursing Prog Note")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
