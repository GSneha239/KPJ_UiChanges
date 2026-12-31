package com.kpj.tests.Inventory_page.StockTakingActivity_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; Stock Taking Activity &gt; Freeze Stock on the new UI. FREEZES one small scope (one item) of Pharmacy Main Store and releases it at the end. */
public class FreezeStock extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public FreezeStock() { super("Inventory_StockTaking_Freeze Stock List"); }

    public static void main(String[] args) { FreezeStock t = new FreezeStock(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Stock Taking Activity - Freeze Stock List", "Inventory > Stock Taking Activity > Freeze Stock (/inventory/freeze-stock)", "&#9888; FREEZES one small scope (one item) of Pharmacy Main Store and releases it at the end.");
        s.start("Freeze Stock", "/inventory/freeze-stock");
        s.clickNew("Open the form", "New", InventorySteps.FREEZE + "/new", "The Freeze Stock form opens");
        s.choose("Store", "fn-store", InventorySteps.MAIN);
        s.refused("Save without any item", "Save", "item");
        s.open(InventorySteps.FREEZE);

        String remark = "Automated freeze " + System.currentTimeMillis() % 100000000L;
        String number = s.freezeOneItem("", remark);
        s.must("The freeze has a number", "Read the message and the list", "A freeze number is shown", !number.isEmpty(), number.isEmpty() ? "No number: release the freeze with remark \"" + remark + "\" on UnFreeze" : number);
        try {
            Locator mine = s.freezes(InventorySteps.FREEZE, number);
            s.selectAndVerify(mine.first());
            Locator log = mine.first().locator("button").filter(new Locator.FilterOptions().setHasText("Changes log"));
            if (log.count() > 0) {
                log.first().click();
                ui.pause(2500);
                String shown = s.dialogOpen() ? PurchaseUi.clean(s.dialog().innerText()) : "";
                s.check("Changes log", "Click Changes log on " + number, "The log of this freeze opens", shown.contains(number), shown.isEmpty() ? "No popup opened " + ui.toastNow() : shown);
                page.keyboard().press("Escape");
                ui.pause(800);
            }
        } finally {
            s.release("[Clean up] ", number, remark);
        }
    }
}
