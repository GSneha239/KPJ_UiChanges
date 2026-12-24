package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Fall Risk Checklist Master</b> in the redesigned nHIS UI. */
public class FallRiskChecklist extends PatientScreen {

    public FallRiskChecklist(Page page) { super(page, "Fall Risk Checklist Master", "/config/app-masters/fall-risk-intervention"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("FC", "Bed rails raised");
        type("fr-code", lastCode, "Code");
        type("fr-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
