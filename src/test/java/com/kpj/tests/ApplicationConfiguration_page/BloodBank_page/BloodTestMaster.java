package com.kpj.tests.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Blood Test Master</b>: Add, enter Code, Remark and Test Result,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class BloodTestMaster extends MasterSaveFlow {

    public BloodTestMaster() { super("ApplicationConfig_BloodBank_BloodTestMaster"); }

    public static void main(String[] args) {
        BloodTestMaster t = new BloodTestMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Blood Bank - Blood Test Master", "Application Configuration > Blood Bank > Blood Test Master",
                "Enter Code, Remark and Test Result, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodTestMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodTestMaster(page);
        if (!open(screen, "Blood Bank", "Blood Test Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark and Test Result", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
