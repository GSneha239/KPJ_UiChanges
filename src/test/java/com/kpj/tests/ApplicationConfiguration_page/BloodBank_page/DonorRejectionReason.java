package com.kpj.tests.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Donor Rejection Reason</b>: enter Code and Remark,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class DonorRejectionReason extends MasterSaveFlow {

    public DonorRejectionReason() { super("ApplicationConfig_BloodBank_DonorRejectionReason"); }

    public static void main(String[] args) {
        DonorRejectionReason t = new DonorRejectionReason();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Blood Bank - Donor Rejection Reason", "Application Configuration > Blood Bank > Donor Rejection Reason",
                "Enter Code and Remark, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.DonorRejectionReason screen =
                new com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.DonorRejectionReason(page);
        if (!open(screen, "Blood Bank", "Donor Rejection Reason")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
