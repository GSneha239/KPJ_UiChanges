package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Histo Template</b>: Add, enter Code, Template Name, Template Type and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class HistoTemplate extends MasterSaveFlow {

    public HistoTemplate() { super("ApplicationConfig_Investigation_HistoTemplate"); }

    public static void main(String[] args) {
        HistoTemplate t = new HistoTemplate();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Histo Template", "Application Configuration > Investigation > Histo Template",
                "Enter Code, Template Name, Template Type and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.HistoTemplate screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.HistoTemplate(page);
        if (!open(screen, "Investigation", "Histo Template")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Template Name, Template Type and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
