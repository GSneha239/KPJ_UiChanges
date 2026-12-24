package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Sub Department Schedule</b>: Add, enter Department, Sub Department, Payable, dates and time slots,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class SubDepartmentSchedule extends MasterSaveFlow {

    public SubDepartmentSchedule() { super("ApplicationConfig_Location_SubDepartmentSchedule"); }

    public static void main(String[] args) {
        SubDepartmentSchedule t = new SubDepartmentSchedule();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Sub Department Schedule", "Application Configuration > Location > Sub Department Schedule",
                "Enter Department, Sub Department, Payable, dates and time slots, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.SubDepartmentSchedule screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.SubDepartmentSchedule(page);
        if (!open(screen, "Location", "Sub Department Schedule")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Department, Sub Department, Payable, dates and time slots", screen::fillDetails)) return;
        verifyStored(screen, "Search the From Date in the table: " + screen.lastCode);
    }
}
