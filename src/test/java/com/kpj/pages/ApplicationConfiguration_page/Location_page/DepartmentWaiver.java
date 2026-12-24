package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Application Configuration &gt; Location &gt; <b>Department Waiver</b> in the redesigned nHIS UI. */
public class DepartmentWaiver extends LocationScreen {

    public DepartmentWaiver(Page page) { super(page, "Department Waiver", "/config/location/department-waivers", "Department Name Filter Input"); }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        expectedCells.clear();
        filters.clear();
        selectExactly("wv-loc", LOCATION, "Location");
        String department = selectUnused("wv-dept", "Department");
        filters.put("Department Name Filter Input", department);
        expectedCells.add(department);
        String policy = selectUnused("wv-tar", "Pricing Policy");
        filters.put("Pricing Policy Name Filter Input", policy);
        String service = selectExactly("wv-svc", "CON0001 - Consultation Fees", "Service");
        filters.put("Service Name Filter Input", service);
        String rate = String.valueOf(ThreadLocalRandom.current().nextInt(11, 99));
        type("wv-days", "7", "Waiver Days");
        type("wv-rate", rate, "Service Rate");
        type("wv-erate", "30", "Emergency Rate");
        expectedCells.addAll(List.of(policy, service, rate + ".00"));
        lastCode = department;
        lastRemark = policy + ", Service Rate " + rate;
        return "Location = " + LOCATION + ", Department = " + department + ", Pricing Policy = " + policy + ", Service = " + service
                + ", Waiver Days = 7, Service Rate = " + rate + ", Emergency Rate = 30";
    }
}
