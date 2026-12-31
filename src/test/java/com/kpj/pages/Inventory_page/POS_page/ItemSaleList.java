package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Inventory &gt; Point Of Sale &gt; Item Sale List in the new nHIS UI: search, item lines of a sale, Print and Print drug label. */
public class ItemSaleList extends BasePage {

    public static final String ROUTE = "/inventory/item-sale";
    private static final String API = "/api/inventory/item-sale/sales";

    public final PurchaseUi ui;

    public ItemSaleList(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public boolean open() { return ui.open("Inventory", "Point Of Sale", ROUTE) && ui.ready("Search"); }

    public String selectStore(String store) { return ui.choose("is-store", 0, store); }

    /** Clicks Search; returns the number of sales listed. */
    public int search() { return ui.searchList(API); }

    public Locator rows() { return page.locator("main table").first().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[type=checkbox]"))); }

    /** The first row carrying the text, or "" when no sale carries it. */
    public String rowWith(String text) {
        Locator row = rows().filter(new Locator.FilterOptions().setHasText(text));
        return row.count() == 0 ? "" : PurchaseUi.clean(row.first().innerText());
    }

    /** Types in a column filter (saleNo, receiptNo, mrn, patientName, patientType); returns the rows left. */
    public int filter(String column, String text) {
        page.locator("main input[aria-label='Filter " + column + "']").first().fill(text);
        ui.pause(1200);
        return rows().count();
    }

    /** Ticks a sale and waits for its items; returns the number of item lines. */
    public int tick(int row) {
        rows().nth(row).locator("input[type=checkbox]").first().check();
        for (int i = 0; i < 24 && itemLines().count() == 0; i++) ui.pause(500);
        ui.pause(800);
        return itemLines().count();
    }

    public void untick(int row) { rows().nth(row).locator("input[type=checkbox]").first().uncheck(); ui.pause(900); }

    /** The lines of the second table (items of the ticked sale); its "nothing here" row is not one. */
    public Locator itemLines() { return page.locator("main table").nth(1).locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("td:nth-child(3)"))); }

    public String items() { return PurchaseUi.clean(String.join(" // ", itemLines().allInnerTexts())); }

    public Locator tapering() { return page.locator("main button[aria-label='View Tapering Dosage']"); }

    public String print() { return ui.act(ui.button("Print"), 5000); }

    public String printDrugLabel() { return ui.act(ui.button("Print drug label"), 5000); }
}
