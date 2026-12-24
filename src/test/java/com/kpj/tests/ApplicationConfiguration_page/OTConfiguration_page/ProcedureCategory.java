package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>Procedure Category</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class ProcedureCategory extends MasterSaveFlow {

    public ProcedureCategory() { super("ApplicationConfiguration_OTConfiguration_ProcedureCategory"); }

    public static void main(String[] args) {
        ProcedureCategory t = new ProcedureCategory();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - Procedure Category", "Application Configuration > OT Configuration > Procedure Category",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.ProcedureCategory screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.ProcedureCategory(page);
        if (!open(screen, "OT Configuration", "Procedure Category")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
