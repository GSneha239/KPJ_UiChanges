package com.kpj.tests.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Blood Discard Reason</b>: enter Code and Remark,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class BloodDiscardReason extends MasterSaveFlow {

    public BloodDiscardReason() { super("ApplicationConfig_BloodBank_BloodDiscardReason"); }

    public static void main(String[] args) {
        BloodDiscardReason t = new BloodDiscardReason();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Blood Bank - Blood Discard Reason", "Application Configuration > Blood Bank > Blood Discard Reason",
                "Enter Code and Remark, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodDiscardReason screen =
                new com.kpj.pages.ApplicationConfiguration_page.BloodBank_page.BloodDiscardReason(page);
        if (!open(screen, "Blood Bank", "Blood Discard Reason")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
