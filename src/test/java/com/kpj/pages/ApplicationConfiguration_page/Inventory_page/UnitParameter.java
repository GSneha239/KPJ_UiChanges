package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Unit Parameter</b> in the redesigned nHIS UI. */
public class UnitParameter extends MasterScreen {

    public UnitParameter(Page page) { super(page, "Unit Parameter", "/inventory/config/unit-parameter"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("UM", "Carton");
        type("cm-code", lastCode, "Code");
        type("cm-description", lastRemark, "Description");
        type("cm-mimsDescription", "Carton", "MIMS Description");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", MIMS Description = Carton";
    }
}
