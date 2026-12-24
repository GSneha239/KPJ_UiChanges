package com.kpj.pages.ApplicationConfiguration_page.Maintenance_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Maintenance &gt; <b>Complaint Status</b> in the redesigned nHIS UI. */
public class MaintenanceComplaintStatus extends MasterScreen {

    public MaintenanceComplaintStatus(Page page) { super(page, "Complaint Status", "/masters/common/maintenance-complaint-status"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("MS", "Technician Assigned");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
