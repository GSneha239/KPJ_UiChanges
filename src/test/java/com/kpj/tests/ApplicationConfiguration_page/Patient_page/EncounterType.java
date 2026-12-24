package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Encounter Type</b>: Add, enter Code, Description and Status,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class EncounterType extends MasterSaveFlow {

    public EncounterType() { super("ApplicationConfig_Patient_EncounterType"); }

    public static void main(String[] args) {
        EncounterType t = new EncounterType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Encounter Type", "Application Configuration > Patient > Encounter Type",
                "Enter Code, Description and Status, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.EncounterType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.EncounterType(page);
        if (!open(screen, "Patient", "Encounter Type")) return;
        if (!add(screen)) return;
        String entered = screen.fillDetails() + ", " + screen.fillLocation();
        step(page, "Enter Code, Description, Status and the Location Details", "Enter Code, Description and Status; select the hospital, Applicable For, Store and Prefix",
                "All details are entered", screen.ok() ? entered : "Problem — " + screen.problems, screen.ok() ? "PASS" : "FAIL");
        if (!screen.ok()) { addSummary("Result", "FAILED — " + screen.problems); return; }
        screen.submit("Submit");
        boolean withLocation = screen.saveSucceeded();
        step(screen.toastPng != null ? screen.toastPng : page.screenshot(), "Verify success toast message", "Click Submit; read the message shown", "A success message appears",
                withLocation ? "Message shown: \"" + screen.lastToast + "\"" : "The Encounter Type cannot be saved when a location is selected. Message shown: \"" + screen.lastToast + "\". Please report this to the development team",
                withLocation ? "PASS" : "FAIL");
        if (!withLocation) {
            // the location is optional, so the rest of the screen is still checked without it
            screen.clearLocation();
            if (!fillAndSubmit(screen, "Code, Description and Status, without a location", screen::fillDetails)) return;
        }
        verifyStored(screen);
        if (!withLocation) addSummary("Problem", "Saving with a location selected fails; saving without a location works");
    }
}
