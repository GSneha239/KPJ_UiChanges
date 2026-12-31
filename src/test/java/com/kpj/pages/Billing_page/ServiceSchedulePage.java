package com.kpj.pages.Billing_page;

import com.google.gson.JsonObject;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;
import java.util.List;

/** Billing &gt; Service Schedule of the redesigned nHIS UI (heading "Service schedule"). */
public class ServiceSchedulePage extends BillingPageScreen {

    public ServiceSchedulePage(Page page) { super(page, "", "Service Schedule", "/billing/service-schedule"); }

    public List<JsonObject> services() { return records("Search", "/service-schedule/fetch"); }

    /** Clicks a service in the list, so that its schedule is shown; the number of dates to plan. */
    public int openService(int row) {
        begin();
        try {
            page.locator("main .ag-row[row-index='" + row + "'] [col-id=mrno]").first().click(new Locator.ClickOptions().setTimeout(8000));
            page.locator("main input[aria-label='Schedule date 1']").waitFor(new Locator.WaitForOptions().setTimeout(15000));
            page.waitForTimeout(500);
        } catch (Exception e) { problems.add("the schedule of the service did not open"); }
        return page.locator("main input[aria-label^='Schedule date ']").count();
    }

    public void plan(int n, LocalDate date, String remark) {
        try {
            page.locator("main input[aria-label='Schedule date " + n + "']").fill(date == null ? "" : date.toString(), new Locator.FillOptions().setTimeout(8000));
            page.locator("main input[aria-label='Remark " + n + "']").fill(remark, new Locator.FillOptions().setTimeout(8000));
            page.keyboard().press("Tab");
            page.waitForTimeout(400);
        } catch (Exception e) { problems.add("schedule date " + n + " or its remark could not be entered"); }
    }

    /** "2026-12-29 remark" of one line of the schedule. */
    public String planned(int n) {
        try { return page.locator("main input[aria-label='Schedule date " + n + "']").inputValue() + " " + page.locator("main input[aria-label='Remark " + n + "']").inputValue(); } catch (Exception e) { return ""; }
    }
}
