package com.kpj.pages.ApplicationConfiguration_page.MRD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; MRD &gt; <b>Discard Reason Master</b> in the redesigned nHIS UI. */
public class DiscardReasonMaster extends MasterScreen {

    public DiscardReasonMaster(Page page) { super(page, "Discard Reason Master", "/masters/common/mrd-discard-reason"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DR", "Retention Period Completed");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
