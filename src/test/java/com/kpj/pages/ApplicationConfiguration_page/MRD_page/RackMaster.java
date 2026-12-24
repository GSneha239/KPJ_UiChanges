package com.kpj.pages.ApplicationConfiguration_page.MRD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; MRD &gt; <b>Rack Master</b> in the redesigned nHIS UI. */
public class RackMaster extends MasterScreen {

    public RackMaster(Page page) { super(page, "Rack Master", "/masters/common/mrd-rack"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("RC", "Rack");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
