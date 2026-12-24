package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Rationale Master</b> in the redesigned nHIS UI. */
public class RationaleMaster extends NursingScreen {

    public RationaleMaster(Page page) { super(page, "Rationale Master", "/nursing/config/rationale-master"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("RA", "Prevents pressure sores");
        type("nc-Code", lastCode, "Code");
        type("nc-RationaleDesc", lastRemark, "Rationale Description");
        String linked = pickSuggestion(page.locator("#nc-InterventionID"), "intervention", "intervention Test", "Intervention Description");
        return "Code = " + lastCode + ", Rationale Description = " + lastRemark + ", Intervention Description = " + linked;
    }
}
