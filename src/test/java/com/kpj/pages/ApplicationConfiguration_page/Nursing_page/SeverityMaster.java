package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Severity</b> in the redesigned nHIS UI. */
public class SeverityMaster extends MasterScreen {

    public SeverityMaster(Page page) { super(page, "Severity", "/masters/common/severity"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("SV", "Moderate Severity");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
