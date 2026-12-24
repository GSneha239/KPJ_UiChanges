package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Monitoring Service</b>: enter Code and Remark,
 * Submit, verify the success toast, then find the saved record. Saves a real record on every run.
 */
public class MonitoringService extends MasterSaveFlow {

    public MonitoringService() { super("ApplicationConfig_Nursing_MonitoringService"); }

    public static void main(String[] args) {
        MonitoringService t = new MonitoringService();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Monitoring Service", "Application Configuration > Nursing > Monitoring Service",
                "Enter Code and Remark, Submit, verify the success message and the saved record.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.MonitoringService screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.MonitoringService(page);
        if (!open(screen, "Nursing", "Monitoring Service")) return;
        if (!fillAndSubmit(screen, "Code and Remark", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
