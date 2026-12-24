package com.kpj.tests.ApplicationConfiguration_page.Equipment_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Equipment &gt; <b>Insurance Agent</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class InsuranceAgent extends MasterSaveFlow {

    public InsuranceAgent() { super("ApplicationConfiguration_Equipment_InsuranceAgent"); }

    public static void main(String[] args) {
        InsuranceAgent t = new InsuranceAgent();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Equipment - Insurance Agent", "Application Configuration > Equipment > Insurance Agent",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Equipment_page.InsuranceAgent screen =
                new com.kpj.pages.ApplicationConfiguration_page.Equipment_page.InsuranceAgent(page);
        if (!open(screen, "Equipment", "Insurance Agent")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
