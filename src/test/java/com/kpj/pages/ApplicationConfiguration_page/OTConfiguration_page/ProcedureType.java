package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; OT Configuration &gt; <b>Procedure Type</b> in the redesigned nHIS UI. */
public class ProcedureType extends MasterScreen {

    public ProcedureType(Page page) { super(page, "Procedure Type", "/ot/config/masters/procedure-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PT", "Keyhole Surgery");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
