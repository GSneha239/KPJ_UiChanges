package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Result</b> in the redesigned nHIS UI. */
public class Result extends MasterScreen {

    public Result(Page page) { super(page, "Result", "/investigation/config/masters/result"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("RS", "Weakly Positive");
        type("icm-code", lastCode, "Code");
        type("icm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
