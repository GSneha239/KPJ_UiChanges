package com.kpj.pages.Billing_page;

import com.google.gson.JsonObject;
import com.microsoft.playwright.Page;

import java.util.List;

/** Billing &gt; Service Consumption of the redesigned nHIS UI, the page with the heading "Service tracking". */
public class ServiceTracking extends BillingPageScreen {

    public ServiceTracking(Page page) { super(page, "", "Service Consumption", "/billing/service-consumption"); }

    public List<JsonObject> services() { return records("Search", "/service-consumption/grid"); }
}
