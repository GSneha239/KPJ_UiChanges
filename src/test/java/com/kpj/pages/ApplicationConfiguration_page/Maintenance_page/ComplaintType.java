package com.kpj.pages.ApplicationConfiguration_page.Maintenance_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Maintenance &gt; <b>Complaint Type</b> in the redesigned nHIS UI. */
public class ComplaintType extends MasterScreen {

    public ComplaintType(Page page) { super(page, "Complaint Type", "/masters/common/maintenance-complaint-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CT", "Water Leakage");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
