package com.kpj.tests.Inventory_page.StockTakingActivity_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; Stock Taking Activity &gt; UnFreeze on the new UI. FREEZES one small scope (one item) of Pharmacy Main Store, then releases that freeze here. */
public class UnFreeze extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public UnFreeze() { super("Inventory_StockTaking_Unfreeze List"); }

    public static void main(String[] args) { UnFreeze t = new UnFreeze(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Stock Taking Activity - Unfreeze List", "Inventory > Stock Taking Activity > UnFreeze (/inventory/unfreeze-stock)", "&#9888; FREEZES one small scope (one item) of Pharmacy Main Store, then releases that freeze here.");
        s.start("UnFreeze", "/inventory/unfreeze-stock");
        s.clickNew("Open the form", "New", InventorySteps.RELEASE + "/new", "The UnFreeze form opens");
        s.choose("Store", "fn-store", InventorySteps.MAIN);
        s.refused("Save without any item", "Save", "please");

        String remark = "Automated release " + System.currentTimeMillis() % 100000000L;
        s.must("[Prepare] Open Freeze Stock", "Open " + InventorySteps.FREEZE, "The list is shown", s.open(InventorySteps.FREEZE), page.url());
        String number = s.freezeOneItem("[Prepare] ", remark);
        s.must("Open UnFreeze", "Open " + InventorySteps.RELEASE, "The UnFreeze list is shown", s.open(InventorySteps.RELEASE), page.url());
        if (!s.release("", number, remark)) return;

        Locator mine = s.freezes(InventorySteps.RELEASE, number);
        s.check("The release is in the list", "UnFreeze list, today, Search", number + " is listed", mine.count() > 0,
                mine.count() > 0 ? PurchaseUi.clean(mine.first().innerText()) : number + " is not among " + s.rows(0).count() + " record(s); " + s.lastSearch);
        if (mine.count() > 0) s.selectAndVerify(mine.first());
        Locator before = s.freezes(InventorySteps.FREEZE, number);
        String row = before.count() > 0 ? PurchaseUi.clean(before.first().innerText()) : "";
        s.check("The stock is free again", "Freeze Stock list, look at " + number, "Its status is Unfrozen", !row.isEmpty() && s.cell(0, before.first(), "Status").equalsIgnoreCase("Unfrozen"), row.isEmpty() ? number + " is not listed" : row);
    }
}
