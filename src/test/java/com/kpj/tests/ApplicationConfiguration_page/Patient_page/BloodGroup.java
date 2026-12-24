package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Blood Group</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class BloodGroup extends MasterSaveFlow {

    public BloodGroup() { super("ApplicationConfig_Patient_BloodGroup"); }

    public static void main(String[] args) {
        BloodGroup t = new BloodGroup();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Blood Group", "Application Configuration > Patient > Blood Group",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.BloodGroup screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.BloodGroup(page);
        if (!open(screen, "Patient", "Blood Group")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
