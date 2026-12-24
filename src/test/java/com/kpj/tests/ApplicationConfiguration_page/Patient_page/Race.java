package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Race</b>: enter Code, Race and Nationality,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class Race extends MasterSaveFlow {

    public Race() { super("ApplicationConfig_Patient_Race"); }

    public static void main(String[] args) {
        Race t = new Race();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Race", "Application Configuration > Patient > Race",
                "Enter Code, Race and Nationality, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.Race screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.Race(page);
        if (!open(screen, "Patient", "Race")) return;
        if (!fillAndSubmit(screen, "Code, Race and Nationality", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
