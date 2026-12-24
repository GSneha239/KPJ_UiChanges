package com.kpj.tests.ApplicationConfiguration_page.MRD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; MRD &gt; <b>MRD CPT Code</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class MRDCPTCode extends MasterSaveFlow {

    public MRDCPTCode() { super("ApplicationConfig_MRD_MRDCPTCode"); }

    public static void main(String[] args) {
        MRDCPTCode t = new MRDCPTCode();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - MRD - MRD CPT Code", "Application Configuration > MRD > MRD CPT Code",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.MRD_page.MRDCPTCode screen =
                new com.kpj.pages.ApplicationConfiguration_page.MRD_page.MRDCPTCode(page);
        if (!open(screen, "MRD", "MRD CPT Code")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
