package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Title</b> in the redesigned nHIS UI. */
public class TitleMaster extends PatientScreen {

    public TitleMaster(Page page) { super(page, "Title", "/config/app-masters/title"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("TT", "Test Title");
        choose("am-GenderID", "Female", "Gender");
        type("am-Code", lastCode, "Code");
        type("am-Description", lastRemark, "Title");
        return "Code = " + lastCode + ", Title = " + lastRemark + ", Gender = Female";
    }
}
