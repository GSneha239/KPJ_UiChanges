package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>KIT Master</b> in the redesigned nHIS UI. */
public class KitMaster extends MasterScreen {

    public KitMaster(Page page) { super(page, "KIT Master", "/inventory/config/kit-master"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("KT", "Wound Care Kit");
        type("kit-code", lastCode, "KIT code");
        type("kit-name", lastRemark, "KIT name");
        String drug = selectSuggestion("kit-item", "tab", "Drug name");
        try {
            page.locator("main input[aria-label='Quantity']").last().fill("2", new Locator.FillOptions().setTimeout(8000));
            button("Add").click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(600);
        } catch (Exception e) { problems.add("the drug and quantity could not be added"); }
        if (ok() && tableRows().stream().noneMatch(r -> r.startsWith(drug + " | 2"))) problems.add("the drug is not listed after clicking Add");
        return "KIT code = " + lastCode + ", KIT name = " + lastRemark + ", Drug = " + drug + ", Quantity = 2";
    }
}
