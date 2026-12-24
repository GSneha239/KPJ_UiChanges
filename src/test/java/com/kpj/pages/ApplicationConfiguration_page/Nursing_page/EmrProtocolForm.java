package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>EMR Protocol Form</b> in the redesigned nHIS UI. */
public class EmrProtocolForm extends MasterScreen {

    public EmrProtocolForm(Page page) { super(page, "EMR Protocol Form", "/masters/common/emr-protocol-form"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("EPF", "Paediatric Protocol");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
