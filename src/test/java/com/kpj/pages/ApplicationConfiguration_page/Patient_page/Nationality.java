package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Nationality</b> in the redesigned nHIS UI. */
public class Nationality extends MasterScreen {

    public Nationality(Page page) { super(page, "Nationality", "/masters/common/nationality"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("NT", "Test Nationality");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Nationality");
        String country = select("cm-country", "Albania", "Country");
        return "Code = " + lastCode + ", Nationality = " + lastRemark + ", Country = " + country;
    }
}
