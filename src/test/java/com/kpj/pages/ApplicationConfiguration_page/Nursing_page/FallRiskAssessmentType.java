package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Assessment Type</b> in the redesigned nHIS UI. */
public class FallRiskAssessmentType extends NursingScreen {

    public FallRiskAssessmentType(Page page) { super(page, "Assessment Type", "/nursing/config/assessment-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("AT", "Balance Assessment");
        type("at-code", lastCode, "Code");
        type("at-desc", lastRemark, "Remark");
        typeIn(page.locator("main [contenteditable=true][aria-label='Interpretation']"), "0 to 24 low risk, 25 and above high risk", "Interpretation");
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Interpretation entered";
    }
}
