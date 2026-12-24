package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Therapy Class</b> (menu label "Therapy Class Master") in the redesigned nHIS UI. */
public class TherapyClass extends MasterScreen {

    public TherapyClass(Page page) { super(page, "Therapy Class Master", "/inventory/config/therapy-class"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("TC", "Antihypertensive");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
