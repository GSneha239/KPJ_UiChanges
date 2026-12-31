package com.kpj.tests.Ip;

/** Application Configuration > General > SMS Log on the redesigned UI (no old script). Read only. */
public class SmsLogUiTest extends GeneralMasterUiBase {

    public SmsLogUiTest() { super("ApplicationConfiguration_General_SmsLog", "SMS Log", "/config/general/sms-log"); }

    private int rows() { return page.locator("main tbody tr:visible").filter(new com.microsoft.playwright.Locator.FilterOptions().setHasNotText("No records")).count(); }

    private void searchLog() {
        page.locator("main button:text-is('Search')").click();
        page.waitForTimeout(5000);
    }

    @Override
    protected void screen() {
        page.waitForTimeout(3000);
        String body = mainText().toUpperCase();
        boolean cols = body.contains("DATE/TIME") && body.contains("NOTIFICATION TYPE") && body.contains("RECIPIENT") && body.contains("STATUS");
        check("Log columns", "Look at the filters and table headings", "The SMS log columns are shown", cols ? "Date/Time, Notification Type, Recipient(s), Status and the rest are shown" : "A column is missing", cols);
        searchLog();
        pass("Search today", "Click Search with today's dates", "The log for today is shown", rows() + " row(s)");
        String from = pickDate("#sl-from", -6, 1);
        searchLog();
        int n = rows();
        String said = said();
        check("Search a date range", "Set From Date six months back and click Search", "The log for the range is shown without an error",
                "From " + from + ": " + (n == 0 ? "No records" : n + " row(s)") + (said.isEmpty() ? "" : " | " + said), !said.toLowerCase().contains("error"));
        type("#sl-mob", "0000000000");
        searchLog();
        check("Filter by mobile number", "Type a number that has no SMS and click Search", "No rows are listed", rows() + " row(s)", rows() == 0);
        page.locator("main button:text-is('Clear')").click();
        page.waitForTimeout(2000);
        String mob = page.locator("#sl-mob").inputValue(), back = page.locator("#sl-from").inputValue();
        check("Clear", "Click Clear", "The filters are reset", "Mobile \"" + mob + "\", From " + back, mob.isEmpty() && !back.equals(from));
    }
}
