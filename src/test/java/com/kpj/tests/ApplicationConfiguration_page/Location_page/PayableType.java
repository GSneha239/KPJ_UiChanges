package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Payable Type</b>: Add, enter Code, Description and Refer Entity,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class PayableType extends MasterSaveFlow {

    public PayableType() { super("ApplicationConfig_Location_PayableType"); }

    public static void main(String[] args) {
        PayableType t = new PayableType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Payable Type", "Application Configuration > Location > Payable Type",
                "Enter Code, Description and Refer Entity, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.PayableType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.PayableType(page);
        if (!open(screen, "Location", "Payable Type")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description and Refer Entity", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
