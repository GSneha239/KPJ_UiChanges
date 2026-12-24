package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

import java.util.regex.Pattern;

/**
 * Application Configuration &gt; Investigation &gt; <b>Pathology Investigation List</b> (menu label "Path Rad Master")
 * in the redesigned nHIS UI. Its Service Item button opens the Service Master list, where the item is added.
 */
public class PathologyInvestigationList extends MasterScreen {

    public PathologyInvestigationList(Page page) { super(page, "Path Rad Master", "/investigation/config/path-rad"); }

    /** Clicks Service Item; true when the Service Master list is shown. */
    public boolean openServiceItems(ServiceItem items) {
        problems.clear();
        try {
            button("Service Item").click(new Locator.ClickOptions().setTimeout(8000));
            for (int i = 0; i < 60 && !items.onScreen(); i++) page.waitForTimeout(250);
            page.waitForTimeout(1200);
        } catch (Exception e) { problems.add("the Service Item button could not be clicked"); }
        if (ok() && !items.onScreen()) problems.add("the Service Master list did not open");
        return ok();
    }

    /** The Service Master list and its entry form. Every method returns what was entered. */
    public static class ServiceItem extends MasterScreen {

        public ServiceItem(Page page) { super(page, "Service Master", "/inventory/config/service-master"); }

        public String enterService() {
            problems.clear();
            newCodeAndRemark("PI", "Serum Sodium Test");
            type("se-code", lastCode, "Service Code");
            type("se-name", lastRemark, "Service Name");
            // "Catherisation Laboratory" is listed too, so the whole name must match
            String group = select(page.locator("p-select[inputid='se-grp'], p-select:has(#se-grp)").first(), "Laboratory",
                    new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Laboratory\\s*$")), "Group");
            page.waitForTimeout(1200);
            String subGroup = select("se-sgrp", "Lab-Biochemistry", "Sub Group");
            return "Service Code = " + lastCode + ", Service Name = " + lastRemark + ", Group = " + group + ", Sub Group = " + subGroup;
        }

        public String selectPricingPolicy() {
            problems.clear();
            try { page.locator("main input[aria-label='Pricing policy SELFPAY / CASH CUSTOMER']").check(new Locator.CheckOptions().setTimeout(10000)); }
            catch (Exception e) { problems.add("the pricing policy SELFPAY / CASH CUSTOMER could not be selected"); }
            return "Pricing Policy = SELFPAY / CASH CUSTOMER";
        }

        public String addCodeType() {
            problems.clear();
            String code = "CT" + lastCode.substring(2);
            choose("se-ct", "HL7", "Code Type");
            type("se-cc", code, "Code");
            type("se-csn", "Sodium " + code, "Service Name");
            clickAddButton(page.locator("main button").filter(exactly("Add")).first(), "the code type");
            if (ok() && tableRows().stream().noneMatch(r -> r.contains(code))) problems.add("the code type is not listed after clicking Add");
            return "Code Type = HL7, Code = " + code + ", Service Name = Sodium " + code;
        }

        public String selectTax() {
            problems.clear();
            try {
                page.locator("main input[aria-label='Tax Service Tax']").check(new Locator.CheckOptions().setTimeout(8000));
                page.locator("main [aria-label='Applicable on Service Tax']").selectOption(new SelectOption().setLabel("Sale Rate"));
                page.locator("main [aria-label='Applicable for Service Tax']").selectOption(new SelectOption().setLabel("Sale"));
                page.locator("main [aria-label='Percentage Service Tax']").fill("6");
            } catch (Exception e) { problems.add("Service Tax could not be selected with its percentage"); }
            return "Tax = Service Tax, Applicable On = Sale Rate, Applicable For = Sale, Percentage = 6";
        }

        public String addSetItem() {
            problems.clear();
            String item = "";
            try {
                page.locator("#se-si").pressSequentially("para");
                Locator suggestion = page.locator("main ul.hits li").first();
                suggestion.waitFor(new Locator.WaitForOptions().setTimeout(15000));
                item = suggestion.innerText().trim();
                suggestion.click();
                page.waitForTimeout(800);
            } catch (Exception e) { problems.add("an Item Name could not be selected from the suggestions"); return ""; }
            clickAddButton(page.locator("main button").filter(exactly("Add")).last(), "the set item");
            String added = item;
            if (ok() && tableRows().stream().noneMatch(r -> r.contains(added))) problems.add("the item is not listed after clicking Add");
            return "Item Name = " + item;
        }

        private void clickAddButton(Locator add, String what) {
            try {
                add.click(new Locator.ClickOptions().setTimeout(8000));
                page.waitForTimeout(700);
            } catch (Exception e) { problems.add(what + " could not be added"); }
        }

        private static Locator.FilterOptions exactly(String text) { return new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + text + "\\s*$")); }
    }
}
