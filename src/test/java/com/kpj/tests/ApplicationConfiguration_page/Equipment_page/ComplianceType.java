package com.kpj.tests.ApplicationConfiguration_page.Equipment_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Equipment &gt; <b>Compliance Type</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class ComplianceType extends MasterSaveFlow {

    public ComplianceType() { super("ApplicationConfiguration_Equipment_ComplianceType"); }

    public static void main(String[] args) {
        ComplianceType t = new ComplianceType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Equipment - Compliance Type", "Application Configuration > Equipment > Compliance Type",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Equipment_page.ComplianceType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Equipment_page.ComplianceType(page);
        if (!open(screen, "Equipment", "Compliance Type")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
