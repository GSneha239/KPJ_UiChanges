package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Location &gt; <b>Payable</b> (menu label "Payable Master") in the redesigned nHIS UI. */
public class Payable extends LocationScreen {

    public Payable(Page page) { super(page, "Payable Master", "/config/location/payables", "Filter Payable Code"); }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PB", "Ahmad Bin Ali");
        type("pe-ic", "900101" + String.format("%06d", System.currentTimeMillis() / 100 % 1000000), "IC Number");
        page.waitForTimeout(1500);
        if (page.locator("#pe-name").isDisabled() && page.locator("#pe-code").isDisabled()) {
            problems.add("Code, Payable Type, Name, Gender and Doctor Type are locked on the form for this hospital login, so a new payable cannot be entered."
                    + " Please ask the administrator whether payables can be added only from the head office login");
            return "";
        }
        type("pe-code", lastCode, "Code");
        String payableType = selectExactly("pe-type", "Doctor", "Payable Type");
        type("pe-name", lastRemark, "Name");
        return "Code = " + lastCode + ", Payable Type = " + payableType + ", Name = " + lastRemark;
    }
}
