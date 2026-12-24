package com.kpj.tests.ApplicationConfiguration_page.Patient_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Patient &gt; <b>Appointment Cancellation Reason</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class AppointmentCancellationReason extends MasterSaveFlow {

    public AppointmentCancellationReason() { super("ApplicationConfig_Patient_AppointmentCancellationReason"); }

    public static void main(String[] args) {
        AppointmentCancellationReason t = new AppointmentCancellationReason();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Patient - Appointment Cancellation Reason", "Application Configuration > Patient > Appointment Cancellation Reason",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Patient_page.AppointmentCancellationReason screen =
                new com.kpj.pages.ApplicationConfiguration_page.Patient_page.AppointmentCancellationReason(page);
        if (!open(screen, "Patient", "Appointment Cancellation Reason")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
