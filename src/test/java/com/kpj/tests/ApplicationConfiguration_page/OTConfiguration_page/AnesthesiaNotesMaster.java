package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>Anesthesia Notes Master</b>: Add, enter Code, Short Description, Stage and Remark,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class AnesthesiaNotesMaster extends MasterSaveFlow {

    public AnesthesiaNotesMaster() { super("ApplicationConfiguration_OTConfiguration_AnesthesiaNotesMaster"); }

    public static void main(String[] args) {
        AnesthesiaNotesMaster t = new AnesthesiaNotesMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - Anesthesia Notes Master", "Application Configuration > OT Configuration > Anesthesia Notes Master",
                "Enter Code, Short Description, Stage and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.AnesthesiaNotesMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.AnesthesiaNotesMaster(page);
        if (!open(screen, "OT Configuration", "Anesthesia Notes Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Short Description, Stage and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
