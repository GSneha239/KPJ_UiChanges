package com.kpj.tests.ApplicationConfiguration_page.Equipment_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Equipment &gt; <b>Amc Agent</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class AmcAgent extends MasterSaveFlow {

    public AmcAgent() { super("ApplicationConfiguration_Equipment_AmcAgent"); }

    public static void main(String[] args) {
        AmcAgent t = new AmcAgent();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Equipment - Amc Agent", "Application Configuration > Equipment > Amc Agent",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Equipment_page.AmcAgent screen =
                new com.kpj.pages.ApplicationConfiguration_page.Equipment_page.AmcAgent(page);
        if (!open(screen, "Equipment", "Amc Agent")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
