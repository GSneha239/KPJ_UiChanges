package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Lab Sample</b>: Add, enter Sample Type Code, Sample Type Name and Remark,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class LabSample extends MasterSaveFlow {

    public LabSample() { super("ApplicationConfig_Investigation_LabSample"); }

    public static void main(String[] args) {
        LabSample t = new LabSample();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Lab Sample", "Application Configuration > Investigation > Lab Sample",
                "Enter Sample Type Code, Sample Type Name and Remark, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.LabSample screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.LabSample(page);
        if (!open(screen, "Investigation", "Lab Sample")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Sample Type Code, Sample Type Name and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
