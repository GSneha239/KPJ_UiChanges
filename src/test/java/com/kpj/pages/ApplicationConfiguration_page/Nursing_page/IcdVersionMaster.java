package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>ICD Version Master</b> in the redesigned nHIS UI. */
public class IcdVersionMaster extends NursingScreen {

    public IcdVersionMaster(Page page) { super(page, "ICD Version Master", "/nursing/config/icd-version"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("IC", "Trial Version");
        type("nc-code", lastCode, "Code");
        type("nc-description", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
