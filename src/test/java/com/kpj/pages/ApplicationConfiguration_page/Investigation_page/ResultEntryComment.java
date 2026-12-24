package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Result Entry Comment</b> in the redesigned nHIS UI. */
public class ResultEntryComment extends MasterScreen {

    public ResultEntryComment(Page page) { super(page, "Result Entry Comment", "/investigation/config/masters/result-entry-comment"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("RC", "Repeat Test Advised");
        type("icm-code", lastCode, "Code");
        type("icm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
