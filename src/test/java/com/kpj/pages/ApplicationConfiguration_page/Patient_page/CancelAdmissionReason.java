package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Cancel Admission</b> in the redesigned nHIS UI. */
public class CancelAdmissionReason extends PatientScreen {

    public CancelAdmissionReason(Page page) { super(page, "Cancel Admission", "/config/app-masters/cancel-admission"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CA", "Bed not available");
        type("am-Code", lastCode, "Code");
        type("am-Description", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
