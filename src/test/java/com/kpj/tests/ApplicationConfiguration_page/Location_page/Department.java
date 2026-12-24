package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Department</b>: Add, enter the department, its location details, Case Template and a favourite diagnosis,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class Department extends MasterSaveFlow {

    public Department() { super("ApplicationConfig_Location_Department"); }

    public static void main(String[] args) {
        Department t = new Department();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Department", "Application Configuration > Location > Department",
                "Enter the department, its location details, Case Template and a favourite diagnosis, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.Department screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.Department(page);
        if (!open(screen, "Location", "Department")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "the department, its location details, Case Template and a favourite diagnosis", screen::fillDetails)) return;
        verifyStored(screen, "Search the Department in the table (its code is given by the system): " + screen.lastCode);
    }
}
