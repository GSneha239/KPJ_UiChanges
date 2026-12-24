package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>Post-Operative Instructions</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class PostOperativeInstructions extends MasterSaveFlow {

    public PostOperativeInstructions() { super("ApplicationConfiguration_OTConfiguration_PostOperativeInstructions"); }

    public static void main(String[] args) {
        PostOperativeInstructions t = new PostOperativeInstructions();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - Post-Operative Instructions", "Application Configuration > OT Configuration > Post-Operative Instructions",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.PostOperativeInstructions screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.PostOperativeInstructions(page);
        if (!open(screen, "OT Configuration", "Post-Operative Instructions")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
