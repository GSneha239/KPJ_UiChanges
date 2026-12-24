package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Unavailable Schedule</b>: Add, enter Schedule Type, Department, dates and times,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class UnavailableSchedule extends MasterSaveFlow {

    public UnavailableSchedule() { super("ApplicationConfig_Location_UnavailableSchedule"); }

    public static void main(String[] args) {
        UnavailableSchedule t = new UnavailableSchedule();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Unavailable Schedule", "Application Configuration > Location > Unavailable Schedule",
                "Enter Schedule Type, Department, dates and times, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.UnavailableSchedule screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.UnavailableSchedule(page);
        if (!open(screen, "Location", "Unavailable Schedule")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Schedule Type, Department, dates and times", screen::fillDetails)) return;
        verifyStored(screen, "Select Schedule Type Department and search the Department in the table: " + screen.lastCode);
    }
}
