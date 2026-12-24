package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Department Waiver</b>: Add, enter Location, Department, Pricing Policy, Service, Waiver Days and rates,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class DepartmentWaiver extends MasterSaveFlow {

    public DepartmentWaiver() { super("ApplicationConfig_Location_DepartmentWaiver"); }

    public static void main(String[] args) {
        DepartmentWaiver t = new DepartmentWaiver();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Department Waiver", "Application Configuration > Location > Department Waiver",
                "Enter Location, Department, Pricing Policy, Service, Waiver Days and rates, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.DepartmentWaiver screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.DepartmentWaiver(page);
        if (!open(screen, "Location", "Department Waiver")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Location, Department, Pricing Policy, Service, Waiver Days and rates", screen::fillDetails)) return;
        verifyStored(screen, "Search the Department and Pricing Policy in the table: " + screen.lastCode);
    }
}
