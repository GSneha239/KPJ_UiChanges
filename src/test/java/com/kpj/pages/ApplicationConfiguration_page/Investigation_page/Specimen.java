package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Specimen</b> in the redesigned nHIS UI. */
public class Specimen extends MasterScreen {

    public Specimen(Page page) { super(page, "Specimen", "/investigation/config/masters/specimen"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("SP", "Urine Specimen");
        type("icm-code", lastCode, "Code");
        type("icm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
