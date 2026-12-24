package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/** Application Configuration &gt; Inventory &gt; <b>Pricing Policy Item Master</b>: a list of item prices per pricing policy (nothing is entered here). */
public class PricingPolicyItemMaster extends MasterScreen {

    public PricingPolicyItemMaster(Page page) { super(page, "Pricing Policy Item Master", "/inventory/config/pricing-policy-item-master"); }

    public List<String> policies() {
        List<String> out = new ArrayList<>();
        try {
            page.locator("p-select[inputid='pi-policy'], p-select:has(#pi-policy)").first().click();
            Locator options = page.locator("li[role=option]");
            options.first().waitFor(new Locator.WaitForOptions().setTimeout(15000));
            for (String t : options.allInnerTexts()) out.add(t.trim());
            page.keyboard().press("Escape");
            page.waitForTimeout(500);
        } catch (Exception e) { problems.add("the Pricing Policy list could not be opened"); }
        return out;
    }

    public String selectPolicy(String name) { return select("pi-policy", name, "Pricing Policy"); }

    /** Clicks Search and returns the item rows, empty when the policy has none. */
    public List<String> search() {
        try {
            page.waitForResponse(r -> r.url().contains("pricing-policy-item"), new Page.WaitForResponseOptions().setTimeout(30000),
                    () -> button("Search").click(new Locator.ClickOptions().setTimeout(8000)));
        } catch (Exception e) { problems.add("the Search did not return an answer"); return new ArrayList<>(); }
        page.waitForTimeout(1500);
        return itemRows();
    }

    public List<String> searchCode(String code) {
        try { page.locator("main input[aria-label='Filter Pricing Policy Service Code']").fill(code, new Locator.FillOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("the code filter box could not be used"); return new ArrayList<>(); }
        List<String> rows = new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            page.waitForTimeout(700);
            rows = itemRows();
            if (!rows.isEmpty() && rows.stream().allMatch(r -> r.contains(code))) return rows;
        }
        return rows;
    }

    private List<String> itemRows() {
        List<String> rows = tableRows();
        rows.removeIf(r -> !r.contains(" | "));
        return rows;
    }
}
