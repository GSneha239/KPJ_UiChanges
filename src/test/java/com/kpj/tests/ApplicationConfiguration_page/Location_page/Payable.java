package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Payable</b>: Add, enter IC Number, Code, Payable Type and Name,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class Payable extends MasterSaveFlow {

    public Payable() { super("ApplicationConfig_Location_Payable Master"); }

    public static void main(String[] args) {
        Payable t = new Payable();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Payable Master", "Application Configuration > Location > Payable Master",
                "Enter IC Number, Code, Payable Type and Name, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.Payable screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.Payable(page);
        if (!open(screen, "Location", "Payable")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "IC Number, Code, Payable Type and Name", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
