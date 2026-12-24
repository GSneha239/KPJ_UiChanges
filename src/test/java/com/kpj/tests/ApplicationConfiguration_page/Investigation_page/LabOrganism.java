package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Lab Organism</b>: Add, enter Code, Description and an antibiotic with its break points,
 * Save, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class LabOrganism extends MasterSaveFlow {

    public LabOrganism() { super("ApplicationConfig_Investigation_LabOrganism"); }

    public static void main(String[] args) {
        LabOrganism t = new LabOrganism();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Lab Organism", "Application Configuration > Investigation > Lab Organism",
                "Enter Code, Description and an antibiotic with its break points, Save, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.LabOrganism screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.LabOrganism(page);
        if (!open(screen, "Investigation", "Lab Organism")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description and an antibiotic with its break points", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
