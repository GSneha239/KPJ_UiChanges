package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Monitoring Template</b> in the redesigned nHIS UI. */
public class MonitoringTemplate extends NursingScreen {

    public MonitoringTemplate(Page page) { super(page, "Monitoring Template", "/nursing/config/monitoring-template"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("MT", "Night Watch");
        type("me-code", lastCode, "Code");
        type("me-desc", lastRemark, "Description");
        type("me-print", "Night Watch", "Print Name");
        check("BLOOD GAS");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Print Name = Night Watch, Group = BLOOD GAS";
    }
}
