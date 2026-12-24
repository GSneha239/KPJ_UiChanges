package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Pregnancy Class</b> (menu label "Pregnancy Class Master") in the redesigned nHIS UI. */
public class PregnancyClass extends MasterScreen {

    public PregnancyClass(Page page) { super(page, "Pregnancy Class Master", "/inventory/config/pregnancy-class"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PC", "Category B");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
