package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Eating Ability</b> in the redesigned nHIS UI. */
public class EatingAbility extends MasterScreen {

    public EatingAbility(Page page) { super(page, "Eating Ability", "/masters/common/eating-ability"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("EA", "Needs Assistance");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
