package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Antibiotics</b> in the redesigned nHIS UI. */
public class Antibiotics extends MasterScreen {

    public Antibiotics(Page page) { super(page, "Antibiotics", "/investigation/config/masters/antibiotics"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("AB", "Amoxicillin");
        type("icm-code", lastCode, "Code");
        type("icm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
