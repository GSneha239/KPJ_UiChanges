package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Interpretation Template</b>: Add, enter Code, Template Name and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class InterpretationTemplate extends MasterSaveFlow {

    public InterpretationTemplate() { super("ApplicationConfig_Investigation_InterpretationTemplate"); }

    public static void main(String[] args) {
        InterpretationTemplate t = new InterpretationTemplate();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Interpretation Template", "Application Configuration > Investigation > Interpretation Template",
                "Enter Code, Template Name and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.InterpretationTemplate screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.InterpretationTemplate(page);
        if (!open(screen, "Investigation", "Interpretation Template")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Template Name and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
