package com.kpj.pages.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Blood Bank &gt; <b>Blood Test Result</b> in the redesigned nHIS UI. */
public class BloodTestResult extends MasterScreen {

    public BloodTestResult(Page page) { super(page, "Blood Test Result", "/masters/common/blood-test-result"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("BTR", "Weak Reactive");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
