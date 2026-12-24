package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Antibiotics</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class Antibiotics extends MasterSaveFlow {

    public Antibiotics() { super("ApplicationConfig_Investigation_Antibiotics"); }

    public static void main(String[] args) {
        Antibiotics t = new Antibiotics();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Antibiotics", "Application Configuration > Investigation > Antibiotics",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.Antibiotics screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.Antibiotics(page);
        if (!open(screen, "Investigation", "Antibiotics")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
