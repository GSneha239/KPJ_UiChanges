package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>Checklist Master</b>: Add, enter Code, Checklist Name, Tag, Checklist Category and Remark,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class ChecklistMaster extends MasterSaveFlow {

    public ChecklistMaster() { super("ApplicationConfiguration_OTConfiguration_ChecklistMaster"); }

    public static void main(String[] args) {
        ChecklistMaster t = new ChecklistMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - Checklist Master", "Application Configuration > OT Configuration > Checklist Master",
                "Enter Code, Checklist Name, Tag, Checklist Category and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.ChecklistMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.ChecklistMaster(page);
        if (!open(screen, "OT Configuration", "Checklist Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Checklist Name, Tag, Checklist Category and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
