package com.kpj.pages.ApplicationConfiguration_page.MRD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; MRD &gt; <b>Box Master</b> in the redesigned nHIS UI. */
public class BoxMaster extends MasterScreen {

    public BoxMaster(Page page) { super(page, "Box Master", "/ancillary/box-master"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("BX", "Box");
        choose("mrd-rack", "Rack 1", "Rack");
        page.waitForTimeout(1500);
        choose("mrd-row", "ROW 1", "Row");
        type("mrd-code", lastCode, "Box Code");
        type("mrd-desc", lastRemark, "Description");
        return "Rack = Rack 1, Row = ROW 1, Box Code = " + lastCode + ", Description = " + lastRemark;
    }
}
