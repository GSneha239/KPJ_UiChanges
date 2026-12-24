package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Questions for Fall Risk Master</b> in the redesigned nHIS UI. */
public class FallRiskQuestion extends PatientScreen {

    public FallRiskQuestion(Page page) { super(page, "Questions for Fall Risk Master", "/config/app-masters/fall-risk-question"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("FQ", "Does the patient use a walking aid");
        type("fr-code", lastCode, "Code");
        type("fr-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
