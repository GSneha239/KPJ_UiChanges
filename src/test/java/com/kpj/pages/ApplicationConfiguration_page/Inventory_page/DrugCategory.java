package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Drug Category</b> in the redesigned nHIS UI. */
public class DrugCategory extends MasterScreen {

    public DrugCategory(Page page) { super(page, "Drug Category", "/inventory/config/drug-category"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DC", "Topical Drugs");
        type("cm-code", lastCode, "Code");
        type("cm-description", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
