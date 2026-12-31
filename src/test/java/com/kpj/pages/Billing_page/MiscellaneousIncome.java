package com.kpj.pages.Billing_page;

import com.google.gson.JsonObject;
import com.microsoft.playwright.Page;

import java.util.List;

/** Billing &gt; Miscellaneous &gt; Miscellaneous Income of the redesigned nHIS UI (heading "Miscellaneous income"). */
public class MiscellaneousIncome extends BillingPageScreen {

    public MiscellaneousIncome(Page page) { super(page, "Miscellaneous", "Miscellaneous Income", "/billing/misc-income"); }

    public List<JsonObject> income() { return records("Search", "/misc-income/grid"); }

    public void enter(String id, String text, String what) {
        try {
            page.locator("#" + id).fill(text);
            page.keyboard().press("Tab");
            page.waitForTimeout(300);
        } catch (Exception e) { problems.add(what + " could not be entered"); }
    }
}
