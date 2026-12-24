package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Store</b> (menu label "Store Details") in the redesigned nHIS UI. */
public class Store extends MasterScreen {

    public Store(Page page) { super(page, "Store Details", "/inventory/config/store-details"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("ST", "Ward Pharmacy Store");
        String contact = "012" + lastCode.substring(2), number = lastCode.substring(2);
        String location = select("sd-loc", "KPJ DAMANSARA", "Location");
        page.waitForTimeout(1000); // the Floor list is loaded for the chosen Location
        String floor = select("sd-floor", "Ground Floor", "Floor");
        type("sd-code", lastCode, "Code");
        type("sd-desc", lastRemark, "Description");
        type("sd-addr", "12 Jalan Damansara", "Store address");
        type("sd-tel", contact, "Store contact no.");
        select("sd-po", "1", "PO approval level");
        type("sd-dl", "DL" + number, "Drug licence no.");
        type("sd-tax", "TX" + number, "Tax no.");
        type("sd-person", "Store Keeper", "Person name");
        String hod = select("sd-hod", "Account Admin", "HOD");
        try {
            page.locator("main label").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*Item Sale\\s*$")))
                    .locator("input").check(new Locator.CheckOptions().setTimeout(8000));
        } catch (Exception e) { problems.add("the Item Sale transaction could not be selected"); }
        type("sd-lp", "1", "Low profit");
        type("sd-hp", "10", "High profit");
        type("sd-pd", "5", "% discount");
        try { button("Add").click(new Locator.ClickOptions().setTimeout(8000)); } catch (Exception e) { problems.add("the discount band could not be added"); }
        page.waitForTimeout(500);
        if (tableRows().stream().noneMatch(r -> r.startsWith("1 | 10 | 5"))) problems.add("the discount band is not shown after clicking Add");
        return "Location = " + location + ", Floor = " + floor + ", Code = " + lastCode + ", Description = " + lastRemark + ", Contact = " + contact
                + ", PO approval level = 1, Drug licence no. = DL" + number + ", Tax no. = TX" + number + ", HOD = " + hod + ", Transaction = Item Sale, Discount = 5% for profit 1 to 10";
    }

    /** Searches the ledger and selects the first result; "" when the list offers nothing. */
    public String selectLedger(String id) {
        for (String text : new String[] {"pharmacy", "store", "stock"}) {
            try {
                Locator box = page.locator("#" + id);
                box.fill("");
                box.pressSequentially(text);
                Locator option = page.locator(".p-autocomplete-overlay li:visible").first();
                option.waitFor(new Locator.WaitForOptions().setTimeout(8000));
                String found = option.innerText().trim();
                if (!found.toLowerCase().contains("no result")) { option.click(); return found; }
            } catch (Exception e) { System.out.println("Store.selectLedger " + id + ": " + e.getMessage()); }
        }
        page.locator("#" + id).fill("");
        page.keyboard().press("Escape");
        return "";
    }
}
