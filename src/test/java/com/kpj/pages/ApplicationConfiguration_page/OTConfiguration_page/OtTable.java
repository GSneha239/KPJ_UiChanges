package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; OT Configuration &gt; <b>OT Table</b> in the redesigned nHIS UI. */
public class OtTable extends MasterScreen {

    public OtTable(Page page) { super(page, "OT Table", "/ot/config/table"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("TB", "Table");
        String theatre = select("tb-th", "General OT", "OT Theatre");
        type("tb-code", lastCode, "Code");
        type("tb-desc", lastRemark, "Remark");
        type("tb-slot", "4", "OT Slot");
        return "OT Theatre = " + theatre + ", Code = " + lastCode + ", Remark = " + lastRemark + ", OT Slot = 4";
    }
}
