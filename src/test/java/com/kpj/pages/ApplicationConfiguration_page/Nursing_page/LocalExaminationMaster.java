package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Local Examination Master</b> in the redesigned nHIS UI. */
public class LocalExaminationMaster extends NursingScreen {

    public LocalExaminationMaster(Page page) { super(page, "Local Examination Master", "/nursing/config/local-examination"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("LE", "Dry Cough");
        lastCode = lastRemark;
        choose("le-group", "General Medicine", "Group");
        page.waitForTimeout(1500);
        type("le-code", lastRemark, "Patient Complaints");
        return "Group = General Medicine, Patient Complaints = " + lastRemark;
    }

    @Override
    public String findSavedRow() {
        page.waitForTimeout(1000);
        choose("le-group", "General Medicine", "Group");
        String entry = findInTree(lastRemark);
        return entry.isEmpty() ? "" : "General Medicine | " + entry;
    }
}
