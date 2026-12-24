package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; OT Configuration &gt; <b>PreoperativeMasterList</b> in the redesigned nHIS UI. */
public class PreoperativeMasterList extends MasterScreen {

    public PreoperativeMasterList(Page page) { super(page, "PreoperativeMasterList", "/ot/config/masters/preoperative-master-list"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PM", "Blood group confirmed");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
