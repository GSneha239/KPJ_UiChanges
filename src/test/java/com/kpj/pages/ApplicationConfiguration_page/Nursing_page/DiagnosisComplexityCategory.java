package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Diagnosis Complexity Category</b> in the redesigned nHIS UI. */
public class DiagnosisComplexityCategory extends MasterScreen {

    public DiagnosisComplexityCategory(Page page) { super(page, "Diagnosis Complexity Category", "/masters/common/diagnosis-complexity-category"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DCC", "Moderate Complexity");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
