package com.kpj.tests.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Blood Donor Type</b>: enter Code and Remark,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class BloodDonorType extends MasterSaveFlow {

    public BloodDonorType() { super("ApplicationConfig_BloodBank_BloodDonorType"); }

    public static void main(String[] args) {
        BloodDonorType t = new BloodDonorType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Blood Bank - Blood Donor Type", "Application Configuration > Blood Bank > Blood Donor Type",
                "Enter Code and Remark, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodDonorType screen =
                new com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodDonorType(page);
        if (!open(screen, "Blood Bank", "Blood Donor Type")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
