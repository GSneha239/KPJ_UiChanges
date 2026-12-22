package com.kpj.pages.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Blood Bank &gt; <b>Blood Bag Component</b> in the redesigned nHIS UI. */
public class BloodBagComponent extends MasterScreen {

    public BloodBagComponent(Page page) { super(page, "Blood Bag Component", "/config/app-masters/blood-bank-bag-component"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("BC", "Cryoprecipitate");
        type("bc-code", lastCode, "Code");
        type("bc-desc", lastRemark, "Remark");
        type("bc-exp", "35", "Expiry");
        type("bc-qty", "250", "Quantity");
        String service = select("bc-svc", "Full Blood Count (FBC)", "Service");
        String crossMatch = select("bc-xsvc", "HC Blood Taking", "Cross Match Service");
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Expiry = 35, Quantity = 250, Service = " + service + ", Cross Match Service = " + crossMatch;
    }
}
