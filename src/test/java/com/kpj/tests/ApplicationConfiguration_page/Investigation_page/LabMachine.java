package com.kpj.tests.ApplicationConfiguration_page.Investigation_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Investigation &gt; <b>Lab Machine</b>: Add, enter the machine details and one parameter,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class LabMachine extends MasterSaveFlow {

    public LabMachine() { super("ApplicationConfig_Investigation_Lab Machine Master"); }

    public static void main(String[] args) {
        LabMachine t = new LabMachine();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Investigation - Lab Machine Master", "Application Configuration > Investigation > Lab Machine Master",
                "Enter the machine details and one parameter, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Investigation_page.LabMachine screen =
                new com.kpj.pages.ApplicationConfiguration_page.Investigation_page.LabMachine(page);
        if (!open(screen, "Investigation", "Lab Machine")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "the machine details and one parameter", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
