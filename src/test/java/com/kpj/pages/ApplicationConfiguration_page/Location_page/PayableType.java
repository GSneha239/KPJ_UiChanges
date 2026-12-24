package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Location &gt; <b>Payable Type</b> in the redesigned nHIS UI. */
public class PayableType extends LocationScreen {

    public PayableType(Page page) { super(page, "Payable Type", "/config/location/payable-types", "Filter Code"); }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PT", "Visiting Therapist");
        type("pt-code", lastCode, "Code");
        type("pt-desc", lastRemark, "Description");
        try { page.locator("#pt-ref").check(new Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Refer Entity could not be selected"); }
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Refer Entity selected";
    }
}
