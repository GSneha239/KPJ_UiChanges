package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Monitoring Group</b>: Add, enter Code, Description, Print Name and a service,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class MonitoringGroup extends MasterSaveFlow {

    public MonitoringGroup() { super("ApplicationConfig_Nursing_MonitoringGroup"); }

    public static void main(String[] args) {
        MonitoringGroup t = new MonitoringGroup();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Monitoring Group", "Application Configuration > Nursing > Monitoring Group",
                "Enter Code, Description, Print Name and a service, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.MonitoringGroup screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.MonitoringGroup(page);
        if (!open(screen, "Nursing", "Monitoring Group")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Description, Print Name and a service", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
