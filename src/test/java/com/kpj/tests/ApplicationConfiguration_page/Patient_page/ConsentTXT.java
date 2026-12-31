package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>ConsentTXT</b>: Add, enter Code, Template Name, Consent Type and the consent text,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class ConsentTXT extends MasterSaveFlow {

    public ConsentTXT() { super("ApplicationConfig_Patient_Consent New"); }

    public static void main(String[] args) {
        ConsentTXT t = new ConsentTXT();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Consent New", "Application Configuration > Patient > Consent New",
                "Enter Code, Template Name, Consent Type and the consent text, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.ConsentTXT screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.ConsentTXT(page);
        if (!open(screen, "Patient", "ConsentTXT")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Template Name, Consent Type and the consent text", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
