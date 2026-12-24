package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;

/** Application Configuration &gt; Patient &gt; <b>Camp Details</b> in the redesigned nHIS UI. */
public class CampDetails extends PatientScreen {

    public CampDetails(Page page) { super(page, "Camp Details", "/config/app-masters/camp"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CP", "Blood Donation");
        choose("cp-type", "Blood Camp", "Camp Type");
        type("cp-code", lastCode, "Code");
        type("cp-desc", lastRemark, "Description");
        String from = pickDate("cp-from", LocalDate.now().plusDays(1), "From Date");
        String to = pickDate("cp-to", LocalDate.now().plusDays(10), "To Date");
        choose("cp-tariff", "SELFPAY / CASH CUSTOMER", "Pricing Policy");
        type("cp-city", "Johor", "City / District");
        String service = "";
        try {
            page.locator("main button").filter(new Locator.FilterOptions().setHasText("Camp Service")).first().click(new Locator.ClickOptions().setTimeout(8000));
            service = suggestion("cp-svc", "CON", "Service Name");
        } catch (Exception e) { problems.add("the Camp Service tab could not be opened"); }
        if (ok() && tableRows().stream().noneMatch(r -> r.contains("CON"))) problems.add("the service is not listed after selecting it");
        return "Camp Type = Blood Camp, Code = " + lastCode + ", Description = " + lastRemark + ", From " + from + " to " + to + ", Pricing Policy = SELFPAY / CASH CUSTOMER, Free Service = " + service;
    }
}
