package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>Surgical Procedure CheckList</b>: Add, enter Category, Code, Description and an Answer,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class SurgeryProcedureChecklist extends MasterSaveFlow {

    public SurgeryProcedureChecklist() { super("ApplicationConfiguration_OTConfiguration_Surgical Procedure Checklist"); }

    public static void main(String[] args) {
        SurgeryProcedureChecklist t = new SurgeryProcedureChecklist();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - Surgical Procedure Checklist", "Application Configuration > OT Configuration > Surgical Procedure Checklist",
                "Enter Category, Code, Description and an Answer, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.SurgeryProcedureChecklist screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.SurgeryProcedureChecklist(page);
        if (!open(screen, "OT Configuration", "Surgical Procedure CheckList")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Category, Code, Description and an Answer", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
