package com.kpj.pages.AncillaryServices_page.CSSD_page;

import com.microsoft.playwright.Page;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Return Item List</b> in the redesigned application ({@code /inventory/cssd-return-item}).
 * Confirmed on L2 (23/12/2026) without saving: New, the stores, the return type, Get issue, the Issue item search dialog and the item row it adds. Save was never clicked.
 */
public class CssdReturnItem extends CssdStockScreen {

    public static final String ROUTE = "/inventory/cssd-return-item";

    public CssdReturnItem(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }

    /** The return form has one table: type the Current Return Qty of its row. */
    public String enterReturnQuantity(int row, String qty) {
        com.microsoft.playwright.Locator box = main().locator("table").first().locator("tbody tr").nth(row).locator("input[aria-label*=\"uantity of\"]").first();
        box.fill(qty);
        box.press("Tab");
        page.waitForTimeout(600);
        return box.inputValue();
    }
}
