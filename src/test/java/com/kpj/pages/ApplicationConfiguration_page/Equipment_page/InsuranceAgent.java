package com.kpj.pages.ApplicationConfiguration_page.Equipment_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Equipment &gt; <b>Insurance Agent</b> in the redesigned nHIS UI. */
public class InsuranceAgent extends MasterScreen {

    public InsuranceAgent(Page page) { super(page, "Insurance Agent", "/masters/common/insurance-agent"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("IA", "Test Insurance Agent");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
