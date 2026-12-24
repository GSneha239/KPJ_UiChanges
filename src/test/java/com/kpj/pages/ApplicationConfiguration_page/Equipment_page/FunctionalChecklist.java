package com.kpj.pages.ApplicationConfiguration_page.Equipment_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Equipment &gt; <b>Functional CheckList</b> in the redesigned nHIS UI. */
public class FunctionalChecklist extends MasterScreen {

    public FunctionalChecklist(Page page) { super(page, "Functional CheckList", "/masters/common/functional-checklist"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("FC", "Check the Alarm Sound");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
