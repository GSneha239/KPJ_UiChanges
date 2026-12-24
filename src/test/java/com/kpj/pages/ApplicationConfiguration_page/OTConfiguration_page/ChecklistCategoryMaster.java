package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; OT Configuration &gt; <b>CheckListCategoryMaster</b> in the redesigned nHIS UI. */
public class ChecklistCategoryMaster extends MasterScreen {

    public ChecklistCategoryMaster(Page page) { super(page, "CheckListCategoryMaster", "/ot/config/masters/check-list-category"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CC", "Equipment Safety");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
