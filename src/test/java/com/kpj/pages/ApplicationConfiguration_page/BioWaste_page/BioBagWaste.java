package com.kpj.pages.ApplicationConfiguration_page.BioWaste_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Biowaste &gt; <b>Biobag Waste</b> (menu label "Waste Bio Bag Type") in the redesigned nHIS UI. */
public class BioBagWaste extends MasterScreen {

    public BioBagWaste(Page page) { super(page, "Waste Bio Bag", "/masters/common/biobag-waste"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("BBW", "Yellow Biobag");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
