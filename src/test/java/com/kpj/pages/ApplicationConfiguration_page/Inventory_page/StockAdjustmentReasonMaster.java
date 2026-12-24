package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Stock Adjustment Reason Master</b> in the redesigned nHIS UI. */
public class StockAdjustmentReasonMaster extends MasterScreen {

    public StockAdjustmentReasonMaster(Page page) { super(page, "Stock Adjustment Reason Master", "/inventory/config/stock-adjustment-reason"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("SA", "Damaged Stock");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
