package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Mode Of Scrap Sale</b> in the redesigned nHIS UI. */
public class ModeOfScrapSale extends MasterScreen {

    public ModeOfScrapSale(Page page) { super(page, "Mode Of Scrap Sale", "/inventory/config/mode-of-scrap-sale"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("MS", "Obsolete Stock");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
