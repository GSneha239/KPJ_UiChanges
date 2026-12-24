package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Order Set</b> in the redesigned nHIS UI. */
public class OrderSet extends NursingScreen {

    public OrderSet(Page page) { super(page, "Order Set", "/nursing/config/order-set"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("OS", "Fever Care Set");
        try { button("Order Set Definition").click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("the Order Set Definition tab could not be opened"); }
        type("os-code", lastCode, "Code");
        type("os-desc", lastRemark, "Remark");
        String diagnosis = pickSuggestion(page.locator("#os-icd11"), "Arenavirus", "1D61 -", "ICD-11 Diagnosis");
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", ICD-11 Diagnosis = " + diagnosis + ", Service = " + addService();
    }

    private String addService() {
        try {
            page.locator("main button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*Service"))).first().click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(500);
            if (!lineListed("Ultrasound")) {
                button("Add Services").click(new Locator.ClickOptions().setTimeout(8000));
                Locator list = page.locator("[role=dialog]:visible").first();
                list.locator("#s-name").fill("ultra", new Locator.FillOptions().setTimeout(10000));
                list.locator("button").filter(new Locator.FilterOptions().setHasText("Search")).first().click();
                list.locator("tbody input[type=checkbox]").first().check(new Locator.CheckOptions().setTimeout(20000));
                list.locator("button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*Add\\s*$"))).first().click();
                page.waitForTimeout(1000);
            }
            if (lineListed("Ultrasound")) return tableRows().get(0);
        } catch (Exception e) { System.out.println("OrderSet.addService: " + e.getMessage()); }
        problems.add("the service could not be added");
        return "";
    }
}
