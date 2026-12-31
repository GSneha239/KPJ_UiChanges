package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.tests.BillingFlow;

/** Billing &gt; Billing Dashboard: the totals and the two charts for 1 year. */
public class BillingDashboardTest extends BillingFlow {

    public BillingDashboardTest() { super("Billing_BillingDashboard"); }

    public static void main(String[] args) { BillingDashboardTest t = new BillingDashboardTest(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Billing - Billing Dashboard", "Billing > Billing Dashboard", "Search the last 1 year and check the bill totals and the payor charts of outpatients and inpatients.");
        if (!start(new BillingPageScreen(page, "", "Billing Dashboard", "/billing/dashboard"))) return;
        String dates = screen.lastYear("bd-from", "bd-to");
        if (!result("Enter From Date and To Date", "Enter a date range of 1 year", "The dates are accepted", screen.ok(), dates, "The dates were not accepted.")) { summary(); return; }
        screen.tapAndWait("Search", 4000);
        page.waitForTimeout(2500);
        for (String type : new String[]{"OPD", "IPD"}) {
            int bills = screen.number("Total " + type + " Bill Count\\s*([\\d,]+)");
            String amount = screen.find(type + "\\s*(?:Bill)?\\s*Total Amount\\s*([\\d.,-]+)");
            result("Total of the " + type + " bills", "Click Search and read the " + type + " totals", "The number and the amount of the bills are shown", bills > 0 && !amount.isEmpty(), bills + " bills, total amount " + amount, "The totals are not shown for the last 1 year.");
            String payors = screen.find(type + " Bill Details.*?(\\d+ payor\\(s\\))");
            result(type + " Bill Details chart", "Look at the " + type + " Bill Details chart", "The chart lists the payors", payors.matches("[1-9].*"), "The chart shows " + payors, "The chart shows no payor.");
        }
        summary();
    }
}
