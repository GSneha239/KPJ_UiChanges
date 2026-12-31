package com.kpj.pages.Billing_page;

import com.google.gson.JsonObject;
import com.microsoft.playwright.Page;

import java.util.List;

/** Billing &gt; Service Tracking Dashboard of the redesigned nHIS UI: today's cases, read only. */
public class ServiceTrackingDashboard extends BillingPageScreen {

    public ServiceTrackingDashboard(Page page) { super(page, "", "Service Tracking Dashboard", "/billing/service-tracking"); }

    public List<JsonObject> refresh() { return records("Refresh", "/service-tracking/list"); }

    /** The number on a tile, -1 when it is not shown. */
    public int tile(String name) { return number(name.replace("(", "\\(").replace(")", "\\)") + " ([\\d,]+)"); }
}
