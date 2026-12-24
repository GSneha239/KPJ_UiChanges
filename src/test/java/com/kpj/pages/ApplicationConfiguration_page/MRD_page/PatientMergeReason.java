package com.kpj.pages.ApplicationConfiguration_page.MRD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; MRD &gt; <b>Patient Merge Reason</b> in the redesigned nHIS UI. */
public class PatientMergeReason extends MasterScreen {

    public PatientMergeReason(Page page) { super(page, "Patient Merge Reason", "/masters/common/patient-merge-reason"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PMR", "Duplicate Walk-in Registration");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
