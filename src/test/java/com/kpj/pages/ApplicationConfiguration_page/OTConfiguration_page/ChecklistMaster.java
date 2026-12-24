package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; OT Configuration &gt; <b>Checklist Master</b> in the redesigned nHIS UI. */
public class ChecklistMaster extends MasterScreen {

    public ChecklistMaster(Page page) { super(page, "Checklist Master", "/ot/config/checklist"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CL", "Consent Signed");
        type("cl-code", lastCode, "Code");
        type("cl-name", lastRemark, "Checklist Name");
        String tag = select("cl-tag", "Normal EMR", "Tag");
        String category = select("cl-cat", "Assessment", "Checklist Category");
        type("cl-rem", "Check before surgery", "Remark");
        return "Code = " + lastCode + ", Checklist Name = " + lastRemark + ", Tag = " + tag + ", Checklist Category = " + category + ", Remark = Check before surgery";
    }
}
