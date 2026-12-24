package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Tint</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class TintMaster extends MasterSaveFlow {

    public TintMaster() { super("ApplicationConfig_Nursing_Tint"); }

    public static void main(String[] args) {
        TintMaster t = new TintMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Tint", "Application Configuration > Nursing > Tint",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.TintMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.TintMaster(page);
        if (!open(screen, "Nursing", "Tint")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
