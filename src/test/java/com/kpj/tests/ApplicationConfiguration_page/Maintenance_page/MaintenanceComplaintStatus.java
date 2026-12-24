package com.kpj.tests.ApplicationConfiguration_page.Maintenance_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Maintenance &gt; <b>Complaint Status</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class MaintenanceComplaintStatus extends MasterSaveFlow {

    public MaintenanceComplaintStatus() { super("ApplicationConfiguration_Maintenance_MaintenanceComplaintStatus"); }

    public static void main(String[] args) {
        MaintenanceComplaintStatus t = new MaintenanceComplaintStatus();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Maintenance - Complaint Status", "Application Configuration > Maintenance > Complaint Status",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Maintenance_page.MaintenanceComplaintStatus screen =
                new com.kpj.pages.ApplicationConfiguration_page.Maintenance_page.MaintenanceComplaintStatus(page);
        if (!open(screen, "Maintenance", "Complaint Status")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
