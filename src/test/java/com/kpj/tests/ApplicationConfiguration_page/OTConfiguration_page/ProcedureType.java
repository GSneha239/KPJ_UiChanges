package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>Procedure Type</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class ProcedureType extends MasterSaveFlow {

    public ProcedureType() { super("ApplicationConfiguration_OTConfiguration_ProcedureType"); }

    public static void main(String[] args) {
        ProcedureType t = new ProcedureType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - Procedure Type", "Application Configuration > OT Configuration > Procedure Type",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.ProcedureType screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.ProcedureType(page);
        if (!open(screen, "OT Configuration", "Procedure Type")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
