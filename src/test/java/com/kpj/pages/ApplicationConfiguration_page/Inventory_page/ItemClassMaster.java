package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Item Class Master</b> (menu label "Item Class Master (New)") in the redesigned nHIS UI. */
public class ItemClassMaster extends MasterScreen {

    public ItemClassMaster(Page page) { super(page, "Item Class Master", "/inventory/config/item-class-new"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("IN", "Dressing");
        type("ic-code", lastCode, "Code");
        type("ic-desc", lastRemark, "Remark");
        type("ic-in", "Apply", "Instruction");
        type("ic-in1", "Yes", "Instruction1");
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Instruction = Apply, Instruction1 = Yes";
    }
}
