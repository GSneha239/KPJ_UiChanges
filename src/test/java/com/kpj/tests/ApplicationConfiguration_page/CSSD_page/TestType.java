package com.kpj.tests.ApplicationConfiguration_page.CSSD_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; CSSD Configuration &gt; <b>Test Type</b>: enter Code and Test Type,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class TestType extends MasterSaveFlow {

    public TestType() { super("ApplicationConfiguration_CSSD_TestType"); }

    public static void main(String[] args) {
        TestType t = new TestType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - CSSD Configuration - Test Type", "Application Configuration > CSSD Configuration > Test Type",
                "Enter Code and Test Type, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.CSSD_page.TestType screen =
                new com.kpj.pages.ApplicationConfiguration_page.CSSD_page.TestType(page);
        if (!open(screen, "CSSD Configuration", "Test Type")) return;
        if (!fillAndSubmit(screen, "Code and Test Type", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
