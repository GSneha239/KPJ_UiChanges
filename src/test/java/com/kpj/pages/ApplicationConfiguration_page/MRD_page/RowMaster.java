package com.kpj.pages.ApplicationConfiguration_page.MRD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; MRD &gt; <b>Row Master</b> in the redesigned nHIS UI. */
public class RowMaster extends MasterScreen {

    public RowMaster(Page page) { super(page, "Row Master", "/ancillary/row-master"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("RW", "ROW");
        choose("mrd-rack", "Rack 1", "Rack");
        type("mrd-code", lastCode, "Row Code");
        type("mrd-desc", lastRemark, "Description");
        return "Rack = Rack 1, Row Code = " + lastCode + ", Description = " + lastRemark;
    }
}
