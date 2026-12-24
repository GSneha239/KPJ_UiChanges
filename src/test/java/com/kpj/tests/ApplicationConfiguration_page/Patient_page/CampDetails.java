package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Camp Details</b>: Add, enter Camp Type, Code, Description, dates, Pricing Policy and a Camp Service,
 * Save, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class CampDetails extends MasterSaveFlow {

    public CampDetails() { super("ApplicationConfig_Patient_CampDetails"); }

    public static void main(String[] args) {
        CampDetails t = new CampDetails();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Camp Details", "Application Configuration > Patient > Camp Details",
                "Enter Camp Type, Code, Description, dates, Pricing Policy and a Camp Service, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.CampDetails screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.CampDetails(page);
        if (!open(screen, "Patient", "Camp Details")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Camp Type, Code, Description, dates, Pricing Policy and a Camp Service", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
