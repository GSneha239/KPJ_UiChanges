package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Billing &gt; Cash Desk Management: opens today's till, without which no payment can be saved. */
public class CashDesk extends BasePage {

    public static final String ROUTE = "/billing/cash-desk";

    private final PurchaseUi ui;

    public CashDesk(Page page, PurchaseUi ui) { super(page); this.ui = ui; }

    public boolean open() {
        boolean there = ui.openNested(ROUTE, "Billing");
        for (int i = 0; i < 30 && status().isEmpty(); i++) ui.pause(500);
        return there;
    }

    /** "Not Opened", "Open", ... as shown beside Till status. */
    public String status() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Till status\\s+(.+?)\\s+Opening date").matcher(PurchaseUi.clean(page.locator("main").innerText()));
        return m.find() ? m.group(1).trim() : "";
    }

    public boolean isOpen() { String s = status().toLowerCase(); return s.contains("open") && !s.contains("not"); }

    /** Chooses the counter (when it is free to choose) and the shift, enters {@code notes} notes of RM10 and clicks Open Till; returns the message shown. */
    public String openTill(String counter, String shift, int notes) {
        if (page.locator("p-select:has(#to-cc)").count() > 0 && (!counter.isEmpty() || ui.chosen("to-cc").toLowerCase().contains("select"))) {
            if (counter.isEmpty()) ui.choose("to-cc", 0); else ui.choose("to-cc", 0, counter);
        }
        ui.choose("to-sh", 0, shift);
        Locator ten = page.locator("main input[aria-label='Quantity RM10']").first();
        ten.scrollIntoViewIfNeeded();
        ten.fill(String.valueOf(notes));
        ten.press("Tab");
        ui.pause(700);
        String said = ui.act(ui.button("Open Till"), 15000);
        ui.pause(2500);
        return said;
    }
}
