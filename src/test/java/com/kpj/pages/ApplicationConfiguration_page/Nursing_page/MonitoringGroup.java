package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Monitoring Group</b> in the redesigned nHIS UI. */
public class MonitoringGroup extends NursingScreen {

    public MonitoringGroup(Page page) { super(page, "Monitoring Group", "/nursing/config/monitoring-group"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("MG", "Airway Monitoring");
        type("me-code", lastCode, "Code");
        type("me-desc", lastRemark, "Description");
        type("me-print", "Airway", "Print Name");
        check("PR/mt");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Print Name = Airway, Service = PR/mt";
    }
}
