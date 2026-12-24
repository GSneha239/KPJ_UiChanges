package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Department Schedule</b>: Add, enter Department and weekly time slots,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class DepartmentSchedule extends MasterSaveFlow {

    public DepartmentSchedule() { super("ApplicationConfig_Location_DepartmentSchedule"); }

    public static void main(String[] args) {
        DepartmentSchedule t = new DepartmentSchedule();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Department Schedule", "Application Configuration > Location > Department Schedule",
                "Enter Department and weekly time slots, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.DepartmentSchedule screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.DepartmentSchedule(page);
        if (!open(screen, "Location", "Department Schedule")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Department and weekly time slots", screen::fillDetails)) return;
        verifyStored(screen, "Search the Department in the table: " + screen.lastCode);
    }
}
