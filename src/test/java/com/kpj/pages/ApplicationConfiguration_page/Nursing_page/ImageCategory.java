package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Image Category</b> in the redesigned nHIS UI. */
public class ImageCategory extends MasterScreen {

    public ImageCategory(Page page) { super(page, "Image Category", "/masters/common/image-category"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("IC", "Forearm");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
