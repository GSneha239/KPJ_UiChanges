package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Item Master</b> (menu label "Service Item Master") in the redesigned nHIS UI. */
public class ItemMaster extends MasterScreen {

    public ItemMaster(Page page) { super(page, "Service Item Master", "/inventory/config/service-item-master"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("SI", "Sterile Gauze Pack");
        String policy = "SELFPAY / CASH CUSTOMER";
        type("se-code", lastCode, "Service Code");
        type("se-name", lastRemark, "Service Name");
        String group = select("se-grp", "Non Drugs", "Group");
        page.waitForTimeout(1000); // the Sub Group list is loaded for the chosen Group
        String subGroup = select("se-sgrp", "Surgical Supplies", "Sub Group");
        try { page.getByLabel("Pricing policy " + policy).check(new com.microsoft.playwright.Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Pricing Policy \"" + policy + "\" could not be selected"); }
        String hsn = "HSN" + lastCode.substring(2);
        type("se-hsn", hsn, "HSN Code");
        return "Service Code = " + lastCode + ", Service Name = " + lastRemark + ", Group = " + group + ", Sub Group = " + subGroup
                + ", Pricing Policy = " + policy + ", HSN Code = " + hsn;
    }
}
