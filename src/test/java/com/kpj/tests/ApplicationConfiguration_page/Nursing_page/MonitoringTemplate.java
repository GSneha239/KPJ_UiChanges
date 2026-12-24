package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Monitoring Template</b>: Add, enter Code, Description, Print Name and a group,
 * Save, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class MonitoringTemplate extends MasterSaveFlow {

    public MonitoringTemplate() { super("ApplicationConfig_Nursing_MonitoringTemplate"); }

    public static void main(String[] args) {
        MonitoringTemplate t = new MonitoringTemplate();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Monitoring Template", "Application Configuration > Nursing > Monitoring Template",
                "Enter Code, Description, Print Name and a group, Save, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.MonitoringTemplate screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.MonitoringTemplate(page);
        if (!open(screen, "Nursing", "Monitoring Template")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description, Print Name and a group", screen::fillDetails, "Save")) return;
        verifyStored(screen);
    }
}
