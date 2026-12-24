package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Lab Sample Suitability</b> in the redesigned nHIS UI. */
public class LabSampleSuitability extends MasterScreen {

    public LabSampleSuitability(Page page) { super(page, "Lab Sample Suitability", "/investigation/config/sample-suitability"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("SS", "Haemolysed Sample");
        type("cb-code", lastCode, "Code");
        type("cb-description", lastRemark, "Description");
        type("cb-remark", "Collect a new sample", "Remark");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Remark = Collect a new sample";
    }
}
