package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; OT Configuration &gt; <b>Intra-Operative Instructions</b> in the redesigned nHIS UI. */
public class IntraOperativeInstructions extends MasterScreen {

    public IntraOperativeInstructions(Page page) { super(page, "Intra-Operative Instructions", "/ot/config/masters/intra-operative-instructions"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("IN", "Keep patient warm");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
