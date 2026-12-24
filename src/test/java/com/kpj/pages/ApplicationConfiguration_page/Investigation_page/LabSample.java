package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Lab Sample</b> (menu label "Lab Test Sample Type") in the redesigned nHIS UI. */
public class LabSample extends MasterScreen {

    public LabSample(Page page) { super(page, "Lab Test Sample Type", "/investigation/config/sample-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("LS", "Plasma");
        type("cb-code", lastCode, "Sample Type Code");
        type("cb-name", lastRemark, "Sample Type Name");
        type("cb-remark", "Plasma sample", "Remark");
        return "Sample Type Code = " + lastCode + ", Sample Type Name = " + lastRemark + ", Remark = Plasma sample";
    }

    @Override
    protected Locator searchBox() {
        return page.locator("main input[aria-label='Filter Sample Type Code']");
    }
}
