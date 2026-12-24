package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Race</b> in the redesigned nHIS UI. */
public class Race extends MasterScreen {

    public Race(Page page) { super(page, "Race", "/masters/common/race"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("RC", "Test Race");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Race");
        String nationality = select("cm-nat", "Albania", "Nationality");
        return "Code = " + lastCode + ", Race = " + lastRemark + ", Nationality = " + nationality;
    }
}
