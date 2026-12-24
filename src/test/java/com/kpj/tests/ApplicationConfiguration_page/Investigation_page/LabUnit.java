package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Lab Unit</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class LabUnit extends MasterSaveFlow {

    public LabUnit() { super("ApplicationConfig_Investigation_LabUnit"); }

    public static void main(String[] args) {
        LabUnit t = new LabUnit();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Lab Unit", "Application Configuration > Investigation > Lab Unit",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.LabUnit screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.LabUnit(page);
        if (!open(screen, "Investigation", "Lab Unit")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
