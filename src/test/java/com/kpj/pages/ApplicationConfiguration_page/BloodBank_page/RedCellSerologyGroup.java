package com.kpj.pages.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Blood Bank &gt; <b>Red Cell Serology Group</b> in the redesigned nHIS UI. */
public class RedCellSerologyGroup extends MasterScreen {

    public RedCellSerologyGroup(Page page) { super(page, "Red Cell Serology Group", "/masters/common/red-cell-serology-group"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("RSG", "Anti-A Reagent");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
