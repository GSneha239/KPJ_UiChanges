package com.kpj.pages.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Blood Bank &gt; <b>Blood Bag Type Master</b> in the redesigned nHIS UI. */
public class BloodBagTypeMaster extends MasterScreen {

    public BloodBagTypeMaster(Page page) { super(page, "Blood Bag Type", "/config/app-masters/blood-bank-bag-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("BT", "Double Bag");
        type("bt-code", lastCode, "Code");
        type("bt-desc", lastRemark, "Remark");
        String item = select("bt-item", "blood bag", "Item");
        String component = "";
        try {
            Locator first = page.locator("main input[type=checkbox][id^='bt-c']").first();
            first.check(new Locator.CheckOptions().setTimeout(8000));
            component = String.valueOf(first.evaluate("e => e.closest('tr').textContent.trim()"));
        } catch (Exception e) { problems.add("a Blood Bag Component could not be selected"); }
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Item = " + item + ", Component = " + component;
    }
}
