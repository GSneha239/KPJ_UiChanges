package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>Procedure Subcategory Master</b>: Add, enter Code, Remark and Category,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class ProcedureSubcategoryMaster extends MasterSaveFlow {

    public ProcedureSubcategoryMaster() { super("ApplicationConfiguration_OTConfiguration_ProcedureSubcategoryMaster"); }

    public static void main(String[] args) {
        ProcedureSubcategoryMaster t = new ProcedureSubcategoryMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - Procedure Subcategory Master", "Application Configuration > OT Configuration > Procedure Subcategory Master",
                "Enter Code, Remark and Category, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.ProcedureSubcategoryMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.ProcedureSubcategoryMaster(page);
        if (!open(screen, "OT Configuration", "Procedure Subcategory Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Remark and Category", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
