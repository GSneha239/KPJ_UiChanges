package com.kpj.pages.ApplicationConfiguration_page.CSSD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Dialysis Configuration &gt; <b>Dialysis Type</b> in the redesigned nHIS UI. */
public class DialysisType extends MasterScreen {

    public DialysisType(Page page) { super(page, "Dialysis Type", "/masters/common/dialysis-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DT", "Hemodiafiltration");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
