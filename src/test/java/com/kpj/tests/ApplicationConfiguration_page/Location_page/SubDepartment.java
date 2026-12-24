package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Sub Department</b>: Add, enter Code, Sub Department, Department, Default HOD and Time Slot,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class SubDepartment extends MasterSaveFlow {

    public SubDepartment() { super("ApplicationConfig_Location_SubDepartment"); }

    public static void main(String[] args) {
        SubDepartment t = new SubDepartment();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Sub Department", "Application Configuration > Location > Sub Department",
                "Enter Code, Sub Department, Department, Default HOD and Time Slot, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.SubDepartment screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.SubDepartment(page);
        if (!open(screen, "Location", "Sub Department")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Sub Department, Department, Default HOD and Time Slot", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
