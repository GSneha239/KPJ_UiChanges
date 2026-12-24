package com.kpj.pages.ApplicationConfiguration_page.Equipment_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Equipment &gt; <b>Preventative CheckList</b> in the redesigned nHIS UI. */
public class PreventiveChecklist extends MasterScreen {

    public PreventiveChecklist(Page page) { super(page, "Preventative CheckList", "/masters/common/preventative-checklist"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PC", "Clean the Filter");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
