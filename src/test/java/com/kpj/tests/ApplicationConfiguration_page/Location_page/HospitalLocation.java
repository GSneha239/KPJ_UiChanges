package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Hospital Location</b>: search the hospital in the table by its code.
 * Read-only: the screen has no Add.
 */
public class HospitalLocation extends MasterSaveFlow {

    public HospitalLocation() { super("ApplicationConfig_Location_HospitalLocation"); }

    public static void main(String[] args) {
        HospitalLocation t = new HospitalLocation();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Hospital Location", "Application Configuration > Location > Hospital Location",
                "Search the hospital in the table by its code. This screen has no Add.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.HospitalLocation screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.HospitalLocation(page);
        if (!open(screen, "Location", "Hospital Location")) return;
        String row = screen.findSavedRow();
        step(page, "Verify the Location in the table", "Search the Code " + screen.lastCode + " in the table's search box", screen.lastRemark + " is listed",
                row.isEmpty() ? screen.lastRemark + " was not found in the table" : "Found in the table: " + row, row.isEmpty() ? "FAIL" : "PASS");
        addSummary("Result", row.isEmpty() ? "FAILED — the location is not listed" : "The location is listed");
    }
}
