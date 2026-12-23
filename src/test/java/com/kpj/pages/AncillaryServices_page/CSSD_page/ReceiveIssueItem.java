package com.kpj.pages.AncillaryServices_page.CSSD_page;

import com.microsoft.playwright.Page;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Receive Issue Item List</b> in the redesigned application ({@code /inventory/cssd-receive-issue}).
 * Confirmed on L2 (23/12/2026) without saving: the list filters, receipts and their items; New, the two required stores, Search, a waiting transfer and its quantity boxes. Save was never clicked.
 */
public class ReceiveIssueItem extends CssdStockScreen {

    public static final String ROUTE = "/inventory/cssd-receive-issue";

    public ReceiveIssueItem(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }
}
