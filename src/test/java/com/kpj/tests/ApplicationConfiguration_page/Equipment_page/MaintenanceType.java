package com.kpj.tests.ApplicationConfiguration_page.Equipment_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Equipment &gt; <b>Maintenance Type</b>: enter Code and Description,
 * Submit, verify the success toast, then find the saved record in the table. Saves a real record on every run.
 */
public class MaintenanceType extends MasterSaveFlow {

    public MaintenanceType() { super("ApplicationConfiguration_Equipment_MaintenanceType"); }

    public static void main(String[] args) {
        MaintenanceType t = new MaintenanceType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Equipment - Maintenance Type", "Application Configuration > Equipment > Maintenance Type",
                "Enter Code and Description, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Equipment_page.MaintenanceType screen =
                new com.kpj.pages.ApplicationConfiguration_page.Equipment_page.MaintenanceType(page);
        if (!open(screen, "Equipment", "Maintenance Type")) return;
        if (!fillAndSubmit(screen, "Code and Description", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
