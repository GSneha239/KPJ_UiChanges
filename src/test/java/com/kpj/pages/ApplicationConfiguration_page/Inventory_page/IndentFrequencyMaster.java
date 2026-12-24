package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/** Application Configuration &gt; Inventory &gt; <b>Indent Frequency Master</b> in the redesigned nHIS UI. */
public class IndentFrequencyMaster extends MasterScreen {

    public IndentFrequencyMaster(Page page) { super(page, "Indent Frequency Master", "/inventory/config/indent-frequency"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        // a store pair can have one schedule, so take another requesting store on every run
        List<String> stores = new ArrayList<>();
        try {
            page.locator("p-select[inputid='if-req'], p-select:has(#if-req)").first().click();
            page.locator("li[role=option]").first().waitFor(new Locator.WaitForOptions().setTimeout(15000));
            for (String s : page.locator("li[role=option]").allInnerTexts()) stores.add(s.trim());
            page.keyboard().press("Escape");
            page.waitForTimeout(400);
        } catch (Exception e) { problems.add("the Requesting Store list could not be opened"); return ""; }
        stores.remove(ISSUING);
        lastCode = select("if-req", stores.get((int) ((System.currentTimeMillis() / 1000) % stores.size())), "Requesting Store");
        page.waitForTimeout(500);
        lastRemark = select("if-iss", ISSUING, "Issuing Store");
        try {
            button("Weekly \\(Default\\)").click(new Locator.ClickOptions().setTimeout(8000));
            page.locator("main input[name='isMonday']").check(new Locator.CheckOptions().setTimeout(8000));
        } catch (Exception e) { problems.add("Weekly and Monday could not be selected"); }
        return "Requesting Store = " + lastCode + ", Issuing Store = " + lastRemark + ", Recurring Cycle = Weekly, Day = Monday";
    }

    private static final String ISSUING = "Pharmacy Main Store";

    /** The saved pair with only Monday selected: the four other days show a dash. */
    @Override
    public String findSavedRow() {
        String expected = lastCode + " | " + lastRemark + " | \u2013 | \u2013 | \u2013 | \u2013";
        for (int i = 0; i < 6; i++) {
            if (searchInTable(lastCode).contains(expected)) return lastCode + " | " + lastRemark + " | Monday";
            page.waitForTimeout(1000);
        }
        return "";
    }
}
