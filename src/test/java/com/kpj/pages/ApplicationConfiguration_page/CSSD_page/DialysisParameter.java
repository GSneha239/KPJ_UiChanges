package com.kpj.pages.ApplicationConfiguration_page.CSSD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Dialysis Configuration &gt; <b>Dialysis Parameter</b> in the redesigned nHIS UI. */
public class DialysisParameter extends MasterScreen {

    public DialysisParameter(Page page) { super(page, "Dialysis Parameter", "/masters/common/dialysis-parameter"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DP", "Blood Flow Rate");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
