package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Inventory &gt; Point Of Sale &gt; Bill List (the old POS &gt; List Of Bills) in the new nHIS UI. */
public class ListOfBills extends BasePage {

    public static final String ROUTE = "/pharmacy/bills";
    private static final String API = "/api/billing/pharmacy-bill-list/search";

    /** The filter dropdowns: id, then caption. */
    public static final String[][] DROPDOWNS = {{"bl-st", "Bill Status"}, {"bl-py", "Payor"}, {"bl-pc", "Payor Category"}, {"bl-loc", "Location"},
            {"bl-dep", "Department"}, {"bl-vt", "Visit Type"}, {"bl-enc", "Encounter Type"}, {"bl-store", "Store"}};

    public final PurchaseUi ui;

    public ListOfBills(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public boolean open() { return ui.open("Inventory", "Point Of Sale", ROUTE) && ui.ready("Search"); }

    /** Leaves the screen and opens it again, so that every filter is back to its default. */
    public boolean reopen() { ui.open("Inventory", "Point Of Sale", ItemSaleList.ROUTE); ui.pause(800); return open(); }

    /** Clicks Search (it is locked while the list loads); returns the number of bills listed. */
    public int search() { return ui.searchList(API); }

    public Locator rows() { return page.locator("main tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[aria-label^='Select bill']"))); }

    public String rowWith(String text) {
        Locator row = rows().filter(new Locator.FilterOptions().setHasText(text));
        return row.count() == 0 ? "" : PurchaseUi.clean(row.first().innerText());
    }

    public String billNo(int row) { return String.valueOf(rows().nth(row).locator("input[aria-label^='Select bill']").first().getAttribute("aria-label")).replace("Select bill", "").trim(); }

    public void tick(int row, boolean on) { rows().nth(row).locator("input[aria-label^='Select bill']").first().setChecked(on); ui.pause(800); }

    /** Clicks View on a bill; true when its pharmacy sale opens. */
    public boolean view(int row) {
        rows().nth(row).locator("button, a").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*View\\s*$"))).first().click();
        for (int i = 0; i < 20 && !page.url().contains("/pharmacy/sale"); i++) ui.pause(500);
        ui.pause(2000);
        return page.url().contains("/pharmacy/sale");
    }

    public boolean openTab(String name) {
        Locator tab = page.locator("main [role=tab]").filter(new Locator.FilterOptions().setHasText(name)).first();
        tab.click();
        ui.pause(3000);
        return "true".equals(tab.getAttribute("aria-selected")) || String.valueOf(tab.getAttribute("class")).contains("on");
    }

    public Locator consolidatedPrints() { return page.locator("main button[aria-label='Print consolidated bill']"); }
}
