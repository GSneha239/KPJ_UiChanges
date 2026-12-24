package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Location &gt; <b>Designation</b> in the redesigned nHIS UI. */
public class Designation extends LocationScreen {

    public Designation(Page page) { super(page, "Designation", "/masters/common/designation", "Filter Code"); }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DG", "Senior Lab Officer");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
