package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Advise Master</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class AdviseMaster extends MasterSaveFlow {

    public AdviseMaster() { super("ApplicationConfig_Nursing_AdviseMaster"); }

    public static void main(String[] args) {
        AdviseMaster t = new AdviseMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Advise Master", "Application Configuration > Nursing > Advise Master",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.AdviseMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.AdviseMaster(page);
        if (!open(screen, "Nursing", "Advise Master")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
