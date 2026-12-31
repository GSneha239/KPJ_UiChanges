package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Parameter</b>: Add, enter the Parameter Details and an Age Wise Range,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class Parameter extends MasterSaveFlow {

    public Parameter() { super("ApplicationConfig_Investigation_Parameter Master"); }

    public static void main(String[] args) {
        Parameter t = new Parameter();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Parameter Master", "Application Configuration > Investigation > Parameter Master",
                "Enter the Parameter Details and an Age Wise Range, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.Parameter screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.Parameter(page);
        if (!open(screen, "Investigation", "Parameter")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "the Parameter Details and an Age Wise Range", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
