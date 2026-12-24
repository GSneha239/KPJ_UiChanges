package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Generic</b> (menu label "Generic Master") in the redesigned nHIS UI. */
public class Generic extends MasterScreen {

    public Generic(Page page) { super(page, "Generic Master", "/inventory/config/generic"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("GN", "Paracetamol Compound");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
