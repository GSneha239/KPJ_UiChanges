package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; OT Configuration &gt; <b>Pre-Operative Instructions</b> in the redesigned nHIS UI. */
public class PreOperativeInstructions extends MasterScreen {

    public PreOperativeInstructions(Page page) { super(page, "Pre-Operative Instructions", "/ot/config/masters/pre-operative-instructions"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PI", "Fast for six hours");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
