package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; OT Configuration &gt; <b>Fact Sheet Master</b> in the redesigned nHIS UI. */
public class FactSheetMaster extends MasterScreen {

    public FactSheetMaster(Page page) { super(page, "Fact Sheet Master", "/ot/config/masters/fact-sheet"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("FS", "Hernia Repair Facts");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
