package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Cash Counter</b>: Add, enter the cash counter details,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class CashCounter extends MasterSaveFlow {

    public CashCounter() { super("ApplicationConfig_Location_CashCounter"); }

    public static void main(String[] args) {
        CashCounter t = new CashCounter();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Cash Counter", "Application Configuration > Location > Cash Counter",
                "Enter the cash counter details, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.CashCounter screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.CashCounter(page);
        if (!open(screen, "Location", "Cash Counter")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "the cash counter details", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
