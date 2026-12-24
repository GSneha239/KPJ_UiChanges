package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Notification</b>: Add, enter Notification Date and Description,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class Notification extends MasterSaveFlow {

    public Notification() { super("ApplicationConfig_Location_Notification"); }

    public static void main(String[] args) {
        Notification t = new Notification();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Notification", "Application Configuration > Location > Notification",
                "Enter Notification Date and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.Notification screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.Notification(page);
        if (!open(screen, "Location", "Notification")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Notification Date and Description", screen::fillDetails)) return;
        verifyStored(screen, "Search the Description in the table: " + screen.lastCode);
    }
}
