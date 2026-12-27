package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Inventory &gt; Point Of Sale &gt; Item Sale Return in the new nHIS UI: the list and the New return form. */
public class ItemSaleReturn extends BasePage {

    public static final String ROUTE = "/inventory/item-sale-return";
    private static final String API = "/api/inventory/item-sale-return/returns";

    public final PurchaseUi ui;
    public String lastMessage = "";

    public ItemSaleReturn(Page page) { super(page); this.ui = new PurchaseUi(page); }

    // ---- list ------------------------------------------------------------------------------------------------------------

    public boolean openList() { return ui.open("Inventory", "Point Of Sale", ROUTE) && ui.ready("Search"); }

    public int search() { return ui.searchList(API); }

    public Locator rows() { return page.locator("main table").first().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[type=checkbox]"))); }

    public String rowWith(String text) {
        Locator row = rows().filter(new Locator.FilterOptions().setHasText(text));
        return row.count() == 0 ? "" : PurchaseUi.clean(row.first().innerText());
    }

    public void tick(String text) { rows().filter(new Locator.FilterOptions().setHasText(text)).first().locator("input[type=checkbox]").first().check(); ui.pause(1500); }

    public String print() { return ui.act(ui.button("Print"), 5000); }

    // ---- form ------------------------------------------------------------------------------------------------------------

    public boolean openNew() {
        if (!page.url().replaceFirst("\\?.*", "").endsWith(ROUTE) && !openList()) return false;
        ui.action("New").click();
        boolean ready = ui.ready("Save");
        ui.pause(1500);
        return ready;
    }

    public boolean back() { ui.action("Back").click(); ui.pause(2500); return page.url().replaceFirst("\\?.*", "").endsWith(ROUTE); }

    public String save() { return ui.act(ui.button("Save"), 40000); }

    private Locator salesDialog() { return page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Sales item search")).last(); }

    private static final String SALE = "input[aria-label^='Select sale']";

    /** Get sales: opens the popup and clicks its Search; returns the number of sales listed, -1 when it did not open. */
    public int getSales() {
        lastMessage = ui.act(ui.button("Get sales"), 2500);
        try { salesDialog().waitFor(new Locator.WaitForOptions().setTimeout(8000)); } catch (Exception e) { return -1; }
        salesDialog().locator("button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*Search\\s*$"))).first().click();
        for (int i = 0; i < 40 && salesDialog().locator(SALE).count() == 0; i++) ui.pause(500);
        return salesDialog().locator(SALE).count();
    }

    /** Ticks the sale (the first one when {@code saleNo} is empty or not listed) and its first item, then OK; returns the sale's name. */
    public String pickSale(String saleNo) {
        Locator sale = salesDialog().locator(SALE + "[aria-label*='" + (saleNo.isEmpty() ? "SALE" : saleNo) + "']");
        if (sale.count() == 0) sale = salesDialog().locator(SALE);
        String name = String.valueOf(sale.first().getAttribute("aria-label")).replace("Select sale", "").trim();
        sale.first().check();
        Locator item = salesDialog().locator("input[type=checkbox][aria-label^='Select ']:not([aria-label^='Select sale']):not([aria-label^='Select all' i])");
        for (int i = 0; i < 24 && item.count() == 0; i++) ui.pause(500);
        if (item.count() > 0 && !item.first().isChecked()) item.first().check();
        ui.pause(700);
        salesDialog().locator("button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*OK\\s*$", java.util.regex.Pattern.CASE_INSENSITIVE))).last().click();
        for (int i = 0; i < 20 && salesDialog().count() > 0; i++) ui.pause(500);
        ui.pause(1500);
        return name;
    }

    public void closeSales() { page.keyboard().press("Escape"); ui.pause(900); }

    public String searchBySaleNo(String saleNo) {
        page.locator("main #r-sale").fill(saleNo);
        return ui.act(page.locator("main button[title='Sale search']").first(), 7000);
    }

    private Locator quantity() { return page.locator("main input[aria-label^='Return quantity']").first(); }

    public int lineCount() { return page.locator("main input[aria-label^='Return quantity']").count(); }

    /** Types the return quantity; returns what the box holds afterwards. */
    public String returnQuantity(String qty) { return ui.fill(quantity(), qty); }

    /** The item is ticked for the return (Get sales ticks it already). */
    public void tickLine() {
        Locator box = page.locator("main tbody input[type=checkbox][aria-label^='Select ']").first();
        if (box.count() > 0 && !box.isChecked()) { box.check(); ui.pause(600); }
    }

    /** The reason on the line, asked for when only a part is returned; "" when the list is empty. */
    public String lineRemark() {
        Locator box = page.locator("main tbody p-select").first();
        if (box.count() == 0) return "";
        for (int i = 0; i < 3; i++) {
            box.click();
            try { ui.options().first().waitFor(new Locator.WaitForOptions().setTimeout(5000)); break; } catch (Exception e) { ui.pause(500); }
        }
        if (ui.options().count() == 0) return "";
        String text = PurchaseUi.clean(ui.options().first().innerText());
        ui.options().first().click();
        ui.pause(700);
        return text.toLowerCase().contains("no results") ? "" : text;
    }

    public void remark(String text) { page.locator("main #r-rmk").fill(text); ui.pause(300); }

    /** "Net return amount" of the footer. */
    public String netReturn() {
        Locator f = page.locator("main .stat.hero strong");
        return f.count() == 0 ? "" : PurchaseUi.clean(f.first().innerText());
    }
}
