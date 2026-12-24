package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Shift Allocation</b>: Add, enter Location, Shift, Opening Balance, dates and a day,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class ShiftAllocation extends MasterSaveFlow {

    public ShiftAllocation() { super("ApplicationConfig_Location_ShiftAllocation"); }

    public static void main(String[] args) {
        ShiftAllocation t = new ShiftAllocation();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Shift Allocation", "Application Configuration > Location > Shift Allocation",
                "Enter Location, Shift, Opening Balance, dates and a day, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.ShiftAllocation screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.ShiftAllocation(page);
        if (!open(screen, "Location", "Shift Allocation")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Location, Shift, Opening Balance, dates and a day", screen::fillDetails)) return;
        verifyStored(screen, "Search the Opening Balance in the table: " + screen.lastCode);
    }
}
