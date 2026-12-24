package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Appointment Reason</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class AppointmentReason extends MasterSaveFlow {

    public AppointmentReason() { super("ApplicationConfig_Patient_AppointmentReason"); }

    public static void main(String[] args) {
        AppointmentReason t = new AppointmentReason();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Appointment Reason", "Application Configuration > Patient > Appointment Reason",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.AppointmentReason screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.AppointmentReason(page);
        if (!open(screen, "Patient", "Appointment Reason")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
