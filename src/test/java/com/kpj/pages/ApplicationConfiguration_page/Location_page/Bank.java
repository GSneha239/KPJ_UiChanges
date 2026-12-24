package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Location &gt; <b>Bank Name</b> (menu label "Bank") in the redesigned nHIS UI. */
public class Bank extends LocationScreen {

    public Bank(Page page) { super(page, "Bank", "/config/location/banks", "Filter Code"); }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("BK", "Community Bank");
        type("bk-code", lastCode, "Code");
        type("bk-name", lastRemark, "Bank Name");
        if (tableRows().stream().noneMatch(r -> r.contains("Visa"))) {
            selectExactly("bk-ct", "Visa", "Credit Card Type");
            type("bk-cm", "1.5", "Credit Card Commission %");
            type("bk-gl", "GL" + lastCode.substring(2), "GL Code");
            clickAddLine("the credit card type");
        }
        if (ok() && tableRows().stream().noneMatch(r -> r.contains("Visa"))) problems.add("the credit card type is not listed after clicking Add");
        return "Code = " + lastCode + ", Bank Name = " + lastRemark + ", Credit Card Type = Visa, Commission = 1.5 %";
    }
}
