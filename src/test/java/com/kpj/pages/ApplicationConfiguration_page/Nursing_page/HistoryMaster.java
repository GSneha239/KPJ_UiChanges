package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>History Master</b> in the redesigned nHIS UI. */
public class HistoryMaster extends NursingScreen {

    public HistoryMaster(Page page) { super(page, "History Master", "/nursing/config/history-master"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("HM", "Travel History");
        type("hm-code", lastCode, "Code");
        type("hm-desc", lastRemark, "Description");
        choose("hm-parent", "Past Medical History", "Parent");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Parent = Past Medical History";
    }

    @Override
    public String findSavedRow() {
        return findInTree(lastCode + " " + lastRemark);
    }
}
