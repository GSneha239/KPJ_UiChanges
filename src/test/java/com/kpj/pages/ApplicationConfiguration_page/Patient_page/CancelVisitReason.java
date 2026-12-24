package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>CancelVisitReason</b> in the redesigned nHIS UI. */
public class CancelVisitReason extends PatientScreen {

    public CancelVisitReason(Page page) { super(page, "CancelVisitReason", "/config/app-masters/cancel-visit-reason"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CV", "Patient left early");
        type("am-Code", lastCode, "Code");
        type("am-Description", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
