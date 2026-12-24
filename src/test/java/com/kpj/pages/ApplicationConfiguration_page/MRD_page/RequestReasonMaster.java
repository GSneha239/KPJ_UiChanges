package com.kpj.pages.ApplicationConfiguration_page.MRD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; MRD &gt; <b>Requested For Reason</b> in the redesigned nHIS UI. */
public class RequestReasonMaster extends MasterScreen {

    public RequestReasonMaster(Page page) { super(page, "Requested For Reason", "/masters/common/requested-for-reason"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("RR", "Insurance Review");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
