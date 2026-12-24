package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Pain Screening Master</b> in the redesigned nHIS UI. */
public class PainScreeningMaster extends NursingScreen {

    public PainScreeningMaster(Page page) { super(page, "Pain Screening Master", "/nursing/config/pain-screening"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PN", "Comfort Scale");
        type("ps-code", lastCode, "Code");
        type("ps-desc", lastRemark, "Remark");
        if (!lineListed("Mild discomfort")) {
            type("ps-cat", "Mild", "Category");
            type("ps-scale", "1-3", "Scale");
            type("ps-det", "Mild discomfort", "Description");
            addLine("Mild discomfort", "the scale line");
        }
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Category = Mild, Scale = 1-3, Description = Mild discomfort";
    }
}
