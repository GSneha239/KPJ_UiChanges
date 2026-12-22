package com.kpj.pages.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Blood Bank &gt; <b>Screening Test Master</b> in the redesigned nHIS UI. */
public class ScreeningTestMaster extends MasterScreen {

    public ScreeningTestMaster(Page page) { super(page, "Screening Test Master", "/config/app-masters/blood-bank-screening-test"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("STM", "Syphilis Screening");
        type("am-Code", lastCode, "Code");
        type("am-Description", lastRemark, "Remark");
        type("am-Comments", "Routine donor check", "Comment");
        choose("am-DefaultResult", "No", "Default Result");
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Comment = Routine donor check, Default Result = No";
    }
}
