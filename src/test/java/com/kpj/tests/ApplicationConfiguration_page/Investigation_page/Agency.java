package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Agency</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class Agency extends MasterSaveFlow {

    public Agency() { super("ApplicationConfig_Investigation_Agency"); }

    public static void main(String[] args) {
        Agency t = new Agency();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Agency", "Application Configuration > Investigation > Agency",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.Agency screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.Agency(page);
        if (!open(screen, "Investigation", "Agency")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
