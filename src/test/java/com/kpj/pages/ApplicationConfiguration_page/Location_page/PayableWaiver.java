package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Application Configuration &gt; Location &gt; <b>Payable Waiver</b> in the redesigned nHIS UI. */
public class PayableWaiver extends LocationScreen {

    public PayableWaiver(Page page) { super(page, "Payable Waiver", "/config/location/payable-waivers", "Payable Name Filter Input"); }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        expectedCells.clear();
        filters.clear();
        selectExactly("wv-loc", LOCATION, "Location");
        String department = selectExactly("wv-dept", "ACCIDENT & EMERGENCY", "Department");
        filters.put("Department Name Filter Input", department);
        expectedCells.add(department);
        // not every doctor has visit types, so take one who has
        String doctor = "";
        List<String> visitTypes = List.of();
        for (int i = 0; i < 8 && visitTypes.isEmpty() && ok(); i++) {
            doctor = selectUnused("wv-doc", "Doctor");
            page.waitForTimeout(1200);
            visitTypes = options("wv-vt", "Visit Type");
        }
        if (visitTypes.isEmpty()) { problems.add("none of the doctors tried has a Visit Type to select"); return ""; }
        String visitType = selectExactly("wv-vt", visitTypes.get(0), "Visit Type");
        filters.put("Payable Name Filter Input", doctor);
        expectedCells.add(doctor);
        String policy = selectUnused("wv-tar", "Pricing Policy");
        filters.put("Pricing Policy Name Filter Input", policy);
        String service = selectExactly("wv-svc", "CON0001 - Consultation Fees", "Service");
        filters.put("Service Name Filter Input", service);
        String rate = String.valueOf(ThreadLocalRandom.current().nextInt(11, 99));
        type("wv-days", "7", "Waiver Days");
        type("wv-rate", rate, "Service Rate");
        type("wv-erate", "30", "Emergency Rate");
        expectedCells.addAll(List.of(policy, service, rate + ".00"));
        lastCode = doctor;
        lastRemark = policy + ", Service Rate " + rate;
        return "Location = " + LOCATION + ", Department = " + department + ", Doctor = " + doctor + ", Visit Type = " + visitType + ", Pricing Policy = " + policy + ", Service = " + service
                + ", Waiver Days = 7, Service Rate = " + rate + ", Emergency Rate = 30";
    }
}
