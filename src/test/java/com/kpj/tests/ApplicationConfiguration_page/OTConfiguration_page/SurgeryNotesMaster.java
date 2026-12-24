package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>Surgery Notes Master</b>: Add, enter Code, Short Description, Stage and Remark,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class SurgeryNotesMaster extends MasterSaveFlow {

    public SurgeryNotesMaster() { super("ApplicationConfiguration_OTConfiguration_SurgeryNotesMaster"); }

    public static void main(String[] args) {
        SurgeryNotesMaster t = new SurgeryNotesMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - Surgery Notes Master", "Application Configuration > OT Configuration > Surgery Notes Master",
                "Enter Code, Short Description, Stage and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.SurgeryNotesMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.SurgeryNotesMaster(page);
        if (!open(screen, "OT Configuration", "Surgery Notes Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Short Description, Stage and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
