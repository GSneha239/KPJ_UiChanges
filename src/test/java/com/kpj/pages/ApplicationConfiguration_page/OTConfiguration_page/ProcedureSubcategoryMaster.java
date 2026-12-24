package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; OT Configuration &gt; <b>Procedure Subcategory Master</b> in the redesigned nHIS UI. */
public class ProcedureSubcategoryMaster extends MasterScreen {

    public ProcedureSubcategoryMaster(Page page) { super(page, "Procedure Subcategory Master", "/ot/config/procedure-subcategory"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("SC", "Day Surgery");
        type("ci-code", lastCode, "Code");
        type("ci-desc", lastRemark, "Remark");
        String category = select("ci-cat", "SIGN IN", "Category");
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Category = " + category;
    }
}
