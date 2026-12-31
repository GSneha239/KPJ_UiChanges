package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Status Tag Master</b>: enter Code and Status Tag,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class StatusTag extends MasterSaveFlow {

    public StatusTag() { super("ApplicationConfig_Nursing_Status Tag Master"); }

    public static void main(String[] args) {
        StatusTag t = new StatusTag();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Status Tag Master", "Application Configuration > Nursing > Status Tag Master",
                "Enter Code and Status Tag, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.StatusTag screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.StatusTag(page);
        if (!open(screen, "Nursing", "Status Tag Master")) return;
        if (!fillAndSubmit(screen, "Code and Status Tag", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
