package com.kpj.tests.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Screening Test Master</b>: Add, enter Code, Remark, Comment and Default Result,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class ScreeningTestMaster extends MasterSaveFlow {

    public ScreeningTestMaster() { super("ApplicationConfig_BloodBank_ScreeningTestMaster"); }

    public static void main(String[] args) {
        ScreeningTestMaster t = new ScreeningTestMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Blood Bank - Screening Test Master", "Application Configuration > Blood Bank > Screening Test Master",
                "Enter Code, Remark, Comment and Default Result, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.ScreeningTestMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.ScreeningTestMaster(page);
        if (!open(screen, "Blood Bank", "Screening Test Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark, Comment and Default Result", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
