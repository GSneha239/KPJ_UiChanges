package com.kpj.pages.ApplicationConfiguration_page.CSSD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Dialysis Configuration &gt; <b>Dialysis Measure</b> in the redesigned nHIS UI. */
public class DialysisMeasure extends MasterScreen {

    public DialysisMeasure(Page page) { super(page, "Dialysis Measure", "/masters/common/dialysis-measure"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DM", "Ultrafiltration Volume");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
