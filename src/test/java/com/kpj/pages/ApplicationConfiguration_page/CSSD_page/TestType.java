package com.kpj.pages.ApplicationConfiguration_page.CSSD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; CSSD Configuration &gt; <b>Test Type</b> in the redesigned nHIS UI. */
public class TestType extends MasterScreen {

    public TestType(Page page) { super(page, "Test Type", "/ancillary/config/test-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("TT", "Bowie-Dick Test");
        type("adm-code", lastCode, "Code");
        type("adm-testtype", lastRemark, "Test Type");
        return "Code = " + lastCode + ", Test Type = " + lastRemark;
    }
}
