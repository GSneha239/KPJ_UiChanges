package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Specimen</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class Specimen extends MasterSaveFlow {

    public Specimen() { super("ApplicationConfiguration_Investigation_Specimen"); }

    public static void main(String[] args) {
        Specimen t = new Specimen();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Specimen", "Application Configuration > Investigation > Specimen",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.Specimen screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.Specimen(page);
        if (!open(screen, "Investigation", "Specimen")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
