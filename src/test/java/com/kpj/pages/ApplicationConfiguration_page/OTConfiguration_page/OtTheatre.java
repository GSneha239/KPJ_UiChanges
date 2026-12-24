package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; OT Configuration &gt; <b>OT Theatre</b> in the redesigned nHIS UI. */
public class OtTheatre extends MasterScreen {

    public OtTheatre(Page page) { super(page, "OT Theatre", "/ot/config/theatre"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("TH", "Minor Theatre");
        type("th-code", lastCode, "Code");
        type("th-desc", lastRemark, "Remark");
        String store = select("th-store", "Operation Theatres", "Store");
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Store = " + store;
    }
}
