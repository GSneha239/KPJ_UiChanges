package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Stock Take Instruction</b> in the redesigned nHIS UI. */
public class StockTakeInstruction extends MasterScreen {

    public StockTakeInstruction(Page page) { super(page, "Stock Take Instruction", "/inventory/config/stock-take-instruction"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("SK", "Count Expired Items Separately");
        type("cm-code", lastCode, "Code");
        type("cm-description", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
