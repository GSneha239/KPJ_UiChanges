package com.kpj.pages.ApplicationConfiguration_page.Equipment_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Equipment &gt; <b>Complaint Status</b> in the redesigned nHIS UI. */
public class ComplaintStatus extends MasterScreen {

    public ComplaintStatus(Page page) { super(page, "Complaint Status", "/masters/common/equipment-complaint-status"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CS", "Waiting for Parts");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
