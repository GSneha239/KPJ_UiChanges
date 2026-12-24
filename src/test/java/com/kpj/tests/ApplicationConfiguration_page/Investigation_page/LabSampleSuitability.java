package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Lab Sample Suitability</b>: Add, enter Code, Description and Remark,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class LabSampleSuitability extends MasterSaveFlow {

    public LabSampleSuitability() { super("ApplicationConfig_Investigation_LabSampleSuitability"); }

    public static void main(String[] args) {
        LabSampleSuitability t = new LabSampleSuitability();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Lab Sample Suitability", "Application Configuration > Investigation > Lab Sample Suitability",
                "Enter Code, Description and Remark, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.LabSampleSuitability screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.LabSampleSuitability(page);
        if (!open(screen, "Investigation", "Lab Sample Suitability")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
