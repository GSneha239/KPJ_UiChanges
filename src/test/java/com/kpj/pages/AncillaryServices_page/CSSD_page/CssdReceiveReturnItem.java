package com.kpj.pages.AncillaryServices_page.CSSD_page;

import com.microsoft.playwright.Page;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Receive Return Item List</b> in the redesigned application ({@code /inventory/cssd-receive-return}).
 * Confirmed on L2 (23/12/2026) without saving: New, the dates, the two required stores, Search, a waiting return and its quantity boxes. Save was never clicked.
 */
public class CssdReceiveReturnItem extends CssdStockScreen {

    public static final String ROUTE = "/inventory/cssd-receive-return";

    public CssdReceiveReturnItem(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }
}
