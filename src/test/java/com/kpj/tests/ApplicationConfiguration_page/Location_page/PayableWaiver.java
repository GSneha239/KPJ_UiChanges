package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Payable Waiver</b>: Add, enter Location, Department, Doctor, Visit Type, Pricing Policy, Service, Waiver Days and rates,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class PayableWaiver extends MasterSaveFlow {

    public PayableWaiver() { super("ApplicationConfig_Location_PayableWaiver"); }

    public static void main(String[] args) {
        PayableWaiver t = new PayableWaiver();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Payable Waiver", "Application Configuration > Location > Payable Waiver",
                "Enter Location, Department, Doctor, Visit Type, Pricing Policy, Service, Waiver Days and rates, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.PayableWaiver screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.PayableWaiver(page);
        if (!open(screen, "Location", "Payable Waiver")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Location, Department, Doctor, Visit Type, Pricing Policy, Service, Waiver Days and rates", screen::fillDetails)) return;
        verifyStored(screen, "Search the Department, Payable and Pricing Policy in the table: " + screen.lastCode);
    }
}
