package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Complaint</b> in the redesigned nHIS UI. */
public class ComplaintMaster extends NursingScreen {

    public ComplaintMaster(Page page) { super(page, "Complaint", "/nursing/config/complaint"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CP", "Mild Headache");
        choose("nc-groupid", "General Medicine", "Group");
        type("nc-Code", lastCode, "Code");
        type("nc-Description", lastRemark, "Complaint");
        return "Group = General Medicine, Code = " + lastCode + ", Complaint = " + lastRemark;
    }
}
