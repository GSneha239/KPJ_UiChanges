package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Modality Schedule</b>: Add, enter Department, Modality and weekly time slots,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class ModalitySchedule extends MasterSaveFlow {

    public ModalitySchedule() { super("ApplicationConfig_Location_ModalitySchedule"); }

    public static void main(String[] args) {
        ModalitySchedule t = new ModalitySchedule();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Modality Schedule", "Application Configuration > Location > Modality Schedule",
                "Enter Department, Modality and weekly time slots, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.ModalitySchedule screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.ModalitySchedule(page);
        if (!open(screen, "Location", "Modality Schedule")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Department, Modality and weekly time slots", screen::fillDetails)) return;
        verifyStored(screen, "Search the Modality in the table: " + screen.lastCode);
    }
}
