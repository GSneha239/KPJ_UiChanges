package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Bank Name</b>: Add, enter Code, Bank Name and a Credit Card Type,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class Bank extends MasterSaveFlow {

    public Bank() { super("ApplicationConfig_Location_Bank"); }

    public static void main(String[] args) {
        Bank t = new Bank();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Bank Name", "Application Configuration > Location > Bank Name",
                "Enter Code, Bank Name and a Credit Card Type, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.Bank screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.Bank(page);
        if (!open(screen, "Location", "Bank Name")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Bank Name and a Credit Card Type", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
