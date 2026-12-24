package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Payor</b> in the redesigned nHIS UI. */
public class Payor extends MasterScreen {

    public Payor(Page page) { super(page, "Payor", "/masters/common/company"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PY", "Test Company");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
