package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Payable Roster</b>: search the people on duty on a Monday, select a record,
 * Submit, verify the success toast, then search the roster again. Saves a real roster line on every run.
 */
public class PayableRoster extends MasterSaveFlow {

    public PayableRoster() { super("ApplicationConfig_Location_PayableRoster"); }

    public static void main(String[] args) {
        PayableRoster t = new PayableRoster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Payable Roster", "Application Configuration > Location > Payable Roster",
                "Search the people on duty, select a record with On Call and Nursing Station, Submit, verify the success message and the saved roster.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.PayableRoster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.PayableRoster(page);
        if (!open(screen, "Location", "Payable Roster")) return;
        String found = screen.search();
        step(page, "Select Date, Location and Department, click Search", "Select a Monday, Location and Department; click Search", "The people on duty are listed",
                screen.ok() ? found : "Problem — " + screen.problems, screen.ok() ? "PASS" : "FAIL");
        if (!screen.ok()) { addSummary("Result", "FAILED — " + screen.problems); return; }
        if (!fillAndSubmit(screen, "the roster: select the record, On Call and Nursing Station", screen::fillDetails)) return;
        verifyStored(screen, "Click Search again for the same date and read the saved roster line");
    }
}
