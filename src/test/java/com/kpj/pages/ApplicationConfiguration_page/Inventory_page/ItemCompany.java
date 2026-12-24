package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Item Company</b> in the redesigned nHIS UI. */
public class ItemCompany extends MasterScreen {

    public ItemCompany(Page page) { super(page, "Item Company", "/inventory/config/item-company"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CO", "Medical Supplies Company");
        type("cm-code", lastCode, "Code");
        type("cm-description", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
