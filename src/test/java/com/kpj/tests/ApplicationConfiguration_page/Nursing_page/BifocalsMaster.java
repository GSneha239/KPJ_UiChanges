package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Bifocals</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class BifocalsMaster extends MasterSaveFlow {

    public BifocalsMaster() { super("ApplicationConfig_Nursing_Bifocals"); }

    public static void main(String[] args) {
        BifocalsMaster t = new BifocalsMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Bifocals", "Application Configuration > Nursing > Bifocals",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.BifocalsMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.BifocalsMaster(page);
        if (!open(screen, "Nursing", "Bifocals")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
