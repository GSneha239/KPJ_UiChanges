package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Location &gt; <b>Cash Counter</b> in the redesigned nHIS UI. */
public class CashCounter extends LocationScreen {

    public CashCounter(Page page) { super(page, "Cash Counter", "/config/location/cash-counters", "Filter Code"); }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CC", "Billing Counter");
        type("cc-code", lastCode, "Cash Counter Code");
        type("cc-name", lastRemark, "Cash Counter");
        selectExactly("cc-loc", LOCATION, "Location");
        // not marked as required, but the server answers with an error when it is left empty
        String costCentre = selectExactly("cc-cost", "Administration", "Cost Centre");
        return "Cash Counter Code = " + lastCode + ", Cash Counter = " + lastRemark + ", Location = " + LOCATION + ", Cost Centre = " + costCentre;
    }
}
