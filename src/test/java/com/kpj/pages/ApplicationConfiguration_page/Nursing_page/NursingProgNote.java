package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Nursing Prog Note</b> in the redesigned nHIS UI. */
public class NursingProgNote extends MasterScreen {

    public NursingProgNote(Page page) { super(page, "Nursing Prog Note", "/masters/common/nursing-progress-note"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("NP", "Patient Resting Well");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
