package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Container</b> in the redesigned nHIS UI. */
public class Container extends MasterScreen {

    public Container(Page page) { super(page, "Container", "/investigation/config/container"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CN", "Citrate Tube");
        type("cb-code", lastCode, "Code");
        type("cb-description", lastRemark, "Description");
        type("cb-color", "#3366cc", "Colour");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Colour = blue (#3366cc)";
    }
}
