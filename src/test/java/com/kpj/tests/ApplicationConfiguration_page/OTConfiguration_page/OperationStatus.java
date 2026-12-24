package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>Operation Status</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class OperationStatus extends MasterSaveFlow {

    public OperationStatus() { super("ApplicationConfiguration_OTConfiguration_OperationStatus"); }

    public static void main(String[] args) {
        OperationStatus t = new OperationStatus();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - Operation Status", "Application Configuration > OT Configuration > Operation Status",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.OperationStatus screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.OperationStatus(page);
        if (!open(screen, "OT Configuration", "Operation Status")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
