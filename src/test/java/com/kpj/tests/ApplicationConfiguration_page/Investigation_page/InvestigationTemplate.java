package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Investigation Template</b>: Add, enter Code, Template Name, Gender and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class InvestigationTemplate extends MasterSaveFlow {

    public InvestigationTemplate() { super("ApplicationConfig_Investigation_InvestigationTemplate"); }

    public static void main(String[] args) {
        InvestigationTemplate t = new InvestigationTemplate();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Investigation Template", "Application Configuration > Investigation > Investigation Template",
                "Enter Code, Template Name, Gender and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.InvestigationTemplate screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.InvestigationTemplate(page);
        if (!open(screen, "Investigation", "Investigation Template")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Template Name, Gender and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
