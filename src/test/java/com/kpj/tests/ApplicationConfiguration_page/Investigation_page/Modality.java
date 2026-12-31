package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Modality</b>: Add, enter Code, Description, Ae Title, Department, Equipment, Time Slot and No. of Patient,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class Modality extends MasterSaveFlow {

    public Modality() { super("ApplicationConfig_Investigation_Modality Master"); }

    public static void main(String[] args) {
        Modality t = new Modality();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Modality Master", "Application Configuration > Investigation > Modality Master",
                "Enter Code, Description, Ae Title, Department, Equipment, Time Slot and No. of Patient, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.Modality screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.Modality(page);
        if (!open(screen, "Investigation", "Modality")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description, Ae Title, Department, Equipment, Time Slot and No. of Patient", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
