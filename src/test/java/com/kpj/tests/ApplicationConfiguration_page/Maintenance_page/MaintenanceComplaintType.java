package com.kpj.tests.ApplicationConfiguration_page.Maintenance_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Maintenance &gt; <b>Complaint Type</b>: enter Code and Description,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class MaintenanceComplaintType extends MasterSaveFlow {

    public MaintenanceComplaintType() { super("ApplicationConfiguration_Maintenance_MaintenanceComplaintType"); }

    public static void main(String[] args) {
        MaintenanceComplaintType t = new MaintenanceComplaintType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Maintenance - Complaint Type", "Application Configuration > Maintenance > Complaint Type",
                "Enter Code and Description, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Maintenance_page.MaintenanceComplaintType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Maintenance_page.MaintenanceComplaintType(page);
        if (!open(screen, "Maintenance", "Complaint Type")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
