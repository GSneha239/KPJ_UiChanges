package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; OT Configuration &gt; <b>Post-Operative Instructions</b> in the redesigned nHIS UI. */
public class PostOperativeInstructions extends MasterScreen {

    public PostOperativeInstructions(Page page) { super(page, "Post-Operative Instructions", "/ot/config/masters/post-operative-instructions"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PO", "Keep wound dry");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
