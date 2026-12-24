package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Income Category</b> in the redesigned nHIS UI. */
public class IncomeCategory extends MasterScreen {

    public IncomeCategory(Page page) { super(page, "Income Category", "/masters/common/income-category"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("IC", "Middle Income");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
