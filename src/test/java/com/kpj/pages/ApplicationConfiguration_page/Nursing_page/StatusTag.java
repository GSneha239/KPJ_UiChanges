package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Status Tag Master</b> in the redesigned nHIS UI. */
public class StatusTag extends NursingScreen {

    public StatusTag(Page page) { super(page, "Status Tag Master", "/nursing/config/status-tag"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("ST", "Under Review");
        type("st-code", lastCode, "Code");
        type("st-name", lastRemark, "Status Tag");
        return "Code = " + lastCode + ", Status Tag = " + lastRemark;
    }

    @Override
    protected Locator searchBox() {
        return page.locator("main input[aria-label='Search status tags']");
    }
}
