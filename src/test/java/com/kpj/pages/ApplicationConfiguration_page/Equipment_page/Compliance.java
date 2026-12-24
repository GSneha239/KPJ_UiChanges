package com.kpj.pages.ApplicationConfiguration_page.Equipment_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Equipment &gt; <b>Compliance</b> in the redesigned nHIS UI. */
public class Compliance extends EquipmentPopupScreen {

    public Compliance(Page page) { super(page, "Compliance", "/masters/compliance"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CM", "Safety Standard");
        type("m-code", lastCode, "Code");
        type("m-desc", lastRemark, "Description");
        String type = selectInPopup("ISO", "Compliance type");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Compliance type = " + type;
    }
}
