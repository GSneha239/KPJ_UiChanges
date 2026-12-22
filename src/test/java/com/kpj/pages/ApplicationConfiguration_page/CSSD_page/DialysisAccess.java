package com.kpj.pages.ApplicationConfiguration_page.CSSD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Dialysis Configuration &gt; <b>Dialysis Access</b> in the redesigned nHIS UI. */
public class DialysisAccess extends MasterScreen {

    public DialysisAccess(Page page) { super(page, "Dialysis Access", "/masters/common/dialysis-access"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DA", "Arteriovenous Fistula");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
