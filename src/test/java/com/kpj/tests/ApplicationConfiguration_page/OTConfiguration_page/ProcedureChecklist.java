package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>Procedure CheckList</b>: Add, enter Category, Code and Remark,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class ProcedureChecklist extends MasterSaveFlow {

    public ProcedureChecklist() { super("ApplicationConfiguration_OTConfiguration_ProcedureChecklist"); }

    public static void main(String[] args) {
        ProcedureChecklist t = new ProcedureChecklist();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - Procedure CheckList", "Application Configuration > OT Configuration > Procedure CheckList",
                "Enter Category, Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.ProcedureChecklist screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.ProcedureChecklist(page);
        if (!open(screen, "OT Configuration", "Procedure CheckList")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Category, Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
