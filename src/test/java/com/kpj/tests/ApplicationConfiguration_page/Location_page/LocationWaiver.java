package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Location Waiver</b>: Add, enter Location, Pricing Policy, Service, Waiver Days and rates,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class LocationWaiver extends MasterSaveFlow {

    public LocationWaiver() { super("ApplicationConfig_Location_LocationWaiver"); }

    public static void main(String[] args) {
        LocationWaiver t = new LocationWaiver();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Location Waiver", "Application Configuration > Location > Location Waiver",
                "Enter Location, Pricing Policy, Service, Waiver Days and rates, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.LocationWaiver screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.LocationWaiver(page);
        if (!open(screen, "Location", "Location Waiver")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Location, Pricing Policy, Service, Waiver Days and rates", screen::fillDetails)) return;
        verifyStored(screen, "Search the Pricing Policy in the table: " + screen.lastCode);
    }
}
