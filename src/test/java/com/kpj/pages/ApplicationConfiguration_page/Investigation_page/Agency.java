package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Agency</b> (menu label "Agency Master") in the redesigned nHIS UI. */
public class Agency extends MasterScreen {

    public Agency(Page page) { super(page, "Agency Master", "/investigation/config/masters/agency"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("AG", "Referral Laboratory");
        type("icm-code", lastCode, "Code");
        type("icm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
