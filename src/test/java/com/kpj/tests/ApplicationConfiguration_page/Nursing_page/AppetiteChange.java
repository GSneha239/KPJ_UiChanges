package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Appetite Change</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class AppetiteChange extends MasterSaveFlow {

    public AppetiteChange() { super("ApplicationConfig_Nursing_AppetiteChange"); }

    public static void main(String[] args) {
        AppetiteChange t = new AppetiteChange();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Appetite Change", "Application Configuration > Nursing > Appetite Change",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.AppetiteChange screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.AppetiteChange(page);
        if (!open(screen, "Nursing", "Appetite Change")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
