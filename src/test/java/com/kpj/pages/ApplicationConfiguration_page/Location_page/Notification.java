package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Location &gt; <b>Notification</b> in the redesigned nHIS UI. */
public class Notification extends LocationScreen {

    public Notification(Page page) { super(page, "Notification", "/config/location/notifications", "Search Description"); }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("", "Fire drill notice");
        lastCode = lastRemark;
        type("nt-desc", lastCode, "Description");
        lastRemark = pickDate("nt-date", randomDayAhead(360), "Notification Date");
        return "Notification Date = " + lastRemark + ", Description = " + lastCode;
    }
}
