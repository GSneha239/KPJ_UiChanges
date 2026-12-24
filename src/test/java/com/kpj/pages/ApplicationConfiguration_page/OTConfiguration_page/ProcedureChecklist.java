package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; OT Configuration &gt; <b>Procedure CheckList</b> in the redesigned nHIS UI. */
public class ProcedureChecklist extends MasterScreen {

    public ProcedureChecklist(Page page) { super(page, "Procedure CheckList", "/ot/config/procedure-checklist"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PC", "Site Marked");
        String category = select("ci-cat", "SIGN IN", "Category");
        type("ci-code", lastCode, "Code");
        type("ci-desc", lastRemark, "Remark");
        return "Category = " + category + ", Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
