package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Booking Type</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class BookingType extends MasterSaveFlow {

    public BookingType() { super("ApplicationConfig_Patient_BookingType"); }

    public static void main(String[] args) {
        BookingType t = new BookingType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Booking Type", "Application Configuration > Patient > Booking Type",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.BookingType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.BookingType(page);
        if (!open(screen, "Patient", "Booking Type")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
