package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Medication Discontinue Reason</b> in the redesigned nHIS UI. */
public class MedicationDiscontinueReason extends NursingScreen {

    public MedicationDiscontinueReason(Page page) { super(page, "Medication Discontinue Reason", "/nursing/config/medication-discontinue-reason"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("MR", "Course Completed");
        type("nc-code", lastCode, "Code");
        type("nc-remark", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
