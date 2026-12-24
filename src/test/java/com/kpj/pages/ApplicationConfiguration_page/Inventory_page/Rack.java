package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Rack</b> in the redesigned nHIS UI. */
public class Rack extends MasterScreen {

    public Rack(Page page) { super(page, "Rack", "/inventory/config/rack"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("RK", "Medicine Rack");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
