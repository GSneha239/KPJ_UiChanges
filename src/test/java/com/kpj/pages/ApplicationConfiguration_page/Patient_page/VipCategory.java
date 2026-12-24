package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>VIP Category</b> in the redesigned nHIS UI. */
public class VipCategory extends MasterScreen {

    public VipCategory(Page page) { super(page, "VIP Category", "/masters/common/vip-category"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("VC", "Test VIP Card");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
