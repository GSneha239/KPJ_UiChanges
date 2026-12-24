package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Organism Comment</b> in the redesigned nHIS UI. */
public class OrganismComment extends MasterScreen {

    public OrganismComment(Page page) { super(page, "Organism Comment", "/investigation/config/organism-comment"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("OC", "No Growth");
        type("cb-code", lastCode, "Code");
        type("cb-description", lastRemark, "Description");
        type("cb-remark", "No growth after 48 hours", "Remark");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Remark = No growth after 48 hours";
    }
}
