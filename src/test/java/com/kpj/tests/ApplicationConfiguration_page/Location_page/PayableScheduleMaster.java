package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Payable Schedule</b>: Add, enter Department, Payable, Consultation Room and weekly time slots,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class PayableScheduleMaster extends MasterSaveFlow {

    public PayableScheduleMaster() { super("ApplicationConfig_Location_PayableScheduleMaster"); }

    public static void main(String[] args) {
        PayableScheduleMaster t = new PayableScheduleMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Payable Schedule", "Application Configuration > Location > Payable Schedule",
                "Enter Department, Payable, Consultation Room and weekly time slots, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.PayableScheduleMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.PayableScheduleMaster(page);
        if (!open(screen, "Location", "Payable Schedule")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Department, Payable, Consultation Room and weekly time slots", screen::fillDetails)) return;
        verifyStored(screen, "Search the Payable in the table: " + screen.lastCode);
    }
}
