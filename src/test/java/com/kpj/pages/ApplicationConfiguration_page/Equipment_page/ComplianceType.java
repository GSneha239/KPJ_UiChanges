package com.kpj.pages.ApplicationConfiguration_page.Equipment_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Equipment &gt; <b>Compliance Type</b> in the redesigned nHIS UI. */
public class ComplianceType extends MasterScreen {

    public ComplianceType(Page page) { super(page, "Compliance Type", "/masters/common/compliance-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CP", "Test Compliance Type");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
