package com.kpj.pages.ApplicationConfiguration_page.Equipment_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Equipment &gt; <b>Complaint Type</b> in the redesigned nHIS UI. */
public class ComplaintType extends EquipmentPopupScreen {

    public ComplaintType(Page page) { super(page, "Complaint Type", "/masters/complaint-types"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CT", "Screen Flicker");
        type("m-code", lastCode, "Code");
        type("m-desc", lastRemark, "Description");
        type("m-expectedResolution", "3", "Expected resolution");
        String period = selectInPopup("Days", "Period");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Expected resolution = 3 " + period;
    }
}
