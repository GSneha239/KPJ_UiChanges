package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Staff Schedule</b>: Add, enter Department, Staff, Consultation Room, Nursing Station and weekly time slots,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class StaffSchedule extends MasterSaveFlow {

    public StaffSchedule() { super("ApplicationConfig_Location_Staff Schedule Master"); }

    public static void main(String[] args) {
        StaffSchedule t = new StaffSchedule();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Staff Schedule Master", "Application Configuration > Location > Staff Schedule",
                "Enter Department, Staff, Consultation Room, Nursing Station and weekly time slots, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.StaffSchedule screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.StaffSchedule(page);
        if (!open(screen, "Location", "Staff Schedule")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Department, Staff, Consultation Room, Nursing Station and weekly time slots", screen::fillDetails)) return;
        verifyStored(screen, "Search the Staff in the table: " + screen.lastCode);
    }
}
