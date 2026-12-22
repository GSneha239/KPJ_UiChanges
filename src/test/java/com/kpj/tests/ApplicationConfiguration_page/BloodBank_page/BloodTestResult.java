package com.kpj.tests.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Blood Test Result</b>: enter Code and Remark,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class BloodTestResult extends MasterSaveFlow {

    public BloodTestResult() { super("ApplicationConfig_BloodBank_BloodTestResult"); }

    public static void main(String[] args) {
        BloodTestResult t = new BloodTestResult();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Blood Bank - Blood Test Result", "Application Configuration > Blood Bank > Blood Test Result",
                "Enter Code and Remark, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodTestResult screen =
                new com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodTestResult(page);
        if (!open(screen, "Blood Bank", "Blood Test Result")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
