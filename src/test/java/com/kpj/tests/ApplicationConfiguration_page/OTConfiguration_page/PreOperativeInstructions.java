package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>Pre-Operative Instructions</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class PreOperativeInstructions extends MasterSaveFlow {

    public PreOperativeInstructions() { super("ApplicationConfiguration_OTConfiguration_PreOperativeInstructions"); }

    public static void main(String[] args) {
        PreOperativeInstructions t = new PreOperativeInstructions();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - Pre-Operative Instructions", "Application Configuration > OT Configuration > Pre-Operative Instructions",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.PreOperativeInstructions screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.PreOperativeInstructions(page);
        if (!open(screen, "OT Configuration", "Pre-Operative Instructions")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
