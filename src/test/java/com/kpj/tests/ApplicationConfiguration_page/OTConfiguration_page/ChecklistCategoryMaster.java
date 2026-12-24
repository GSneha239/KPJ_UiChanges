package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>CheckListCategoryMaster</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class ChecklistCategoryMaster extends MasterSaveFlow {

    public ChecklistCategoryMaster() { super("ApplicationConfiguration_OTConfiguration_ChecklistCategoryMaster"); }

    public static void main(String[] args) {
        ChecklistCategoryMaster t = new ChecklistCategoryMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - CheckListCategoryMaster", "Application Configuration > OT Configuration > CheckListCategoryMaster",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.ChecklistCategoryMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.ChecklistCategoryMaster(page);
        if (!open(screen, "OT Configuration", "CheckListCategoryMaster")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
