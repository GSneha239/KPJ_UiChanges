package com.kpj.tests.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; OT Configuration &gt; <b>Anesthesia Type</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class AnesthesiaType extends MasterSaveFlow {

    public AnesthesiaType() { super("ApplicationConfiguration_OTConfiguration_AnesthesiaType"); }

    public static void main(String[] args) {
        AnesthesiaType t = new AnesthesiaType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - OT Configuration - Anesthesia Type", "Application Configuration > OT Configuration > Anesthesia Type",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.AnesthesiaType screen =
                new com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page.AnesthesiaType(page);
        if (!open(screen, "OT Configuration", "Anesthesia Type")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
