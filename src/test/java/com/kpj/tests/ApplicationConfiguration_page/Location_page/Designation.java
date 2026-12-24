package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Designation</b>: enter Code and Remark,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class Designation extends MasterSaveFlow {

    public Designation() { super("ApplicationConfig_Location_Designation"); }

    public static void main(String[] args) {
        Designation t = new Designation();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Designation", "Application Configuration > Location > Designation",
                "Enter Code and Remark, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.Designation screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.Designation(page);
        if (!open(screen, "Location", "Designation")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
