package com.kpj.tests.ApplicationConfiguration_page.Location_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Location &gt; <b>Consultation Room</b>: enter Code and Remark,
 * Submit, verify the success toast, then search the record in the table. Saves a real record on every run.
 */
public class ConsultationRoom extends MasterSaveFlow {

    public ConsultationRoom() { super("ApplicationConfig_Location_ConsultationRoom"); }

    public static void main(String[] args) {
        ConsultationRoom t = new ConsultationRoom();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Location - Consultation Room", "Application Configuration > Location > Consultation Room",
                "Enter Code and Remark, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Location_page.ConsultationRoom screen =
                new com.kpj.pages.ApplicationConfiguration_page.Location_page.ConsultationRoom(page);
        if (!open(screen, "Location", "Consultation Room")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
