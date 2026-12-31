package com.kpj.pages.Billing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.List;

/** Page Object for Billing &gt; Online Payments ({@code /billing/online-payments}) on the redesigned UI. */
public class OnlinePaymentsPage extends BillingScreen {

    public OnlinePaymentsPage(Page page) { super(page, "/billing/online-payments", "/api/billing/finance/online-payments/list"); }

    public Locator mrn() { return field("MRN"); }
    public Locator billNo() { return field("Bill No"); }
    public Locator showSelect() { return dropdown(0); }
    public Locator statusSelect() { return dropdown(1); }

    public int search() { return sendSearch(); }

    /** Buttons or links that would start, change or cancel a payment. */
    public List<String> paymentActions() { return actionsMatching("pay|cancel|refund|void|retry|send|resend|receipt|settle|add|edit|delete|save"); }
}
