package com.kpj.pages.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Blood Bank &gt; <b>Blood Test Master</b> in the redesigned nHIS UI. */
public class BloodTestMaster extends MasterScreen {

    public BloodTestMaster(Page page) { super(page, "Blood Test Master", "/config/app-masters/blood-bank-blood-test"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("BTM", "Hepatitis Screening");
        type("am-Code", lastCode, "Code");
        type("am-Description", lastRemark, "Remark");
        choose("am-TestID", "Negative", "Test Result");
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Test Result = Negative";
    }
}
