package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Tag Creation</b> in the redesigned nHIS UI. */
public class TagCreation extends NursingScreen {

    public TagCreation(Page page) { super(page, "Tag Creation", "/nursing/config/tag-creation"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("TG", "Ward Round Notes");
        type("nc-code", lastCode, "Code");
        type("nc-description", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
