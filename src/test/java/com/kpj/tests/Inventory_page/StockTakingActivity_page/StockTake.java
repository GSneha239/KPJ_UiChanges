package com.kpj.tests.Inventory_page.StockTakingActivity_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; Stock Taking Activity &gt; Stock Take on the new UI. SAVES ONE REAL stock take (not approved, so no stock changes) and closes it at the end. */
public class StockTake extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public StockTake() { super("Inventory_StockTaking_Physical Stock List"); }

    public static void main(String[] args) { StockTake t = new StockTake(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Stock Taking Activity - Physical Stock List", "Inventory > Stock Taking Activity > Stock Take (/inventory/physical-stock)", "&#9888; SAVES ONE REAL stock take (not approved, so no stock changes) and closes it at the end.");
        s.start("Stock Take", "/inventory/physical-stock");
        s.clickNew("Open the form", "New", InventorySteps.TAKE + "/new", "The Stock Take form opens");
        s.refused("Save without choosing a freeze", "Save", "freeze");
        s.open(InventorySteps.TAKE);

        String number = s.stockTake("", "Automated stock take " + System.currentTimeMillis() % 100000000L, -1);
        Locator mine = s.rows(0).filter(new Locator.FilterOptions().setHasText(number));
        s.selectAndVerify(mine.first());
        s.report("Click Print and verify the PDF", "Print");

        // close this run's own record, so that nobody approves it by mistake
        Locator close = mine.first().locator("button").filter(new Locator.FilterOptions().setHasText("Forcefully close"));
        if (close.count() == 0) close = page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText("Forcefully close"));
        s.must("Forcefully close is offered", "Look at " + number, "The button is there", close.count() > 0, close.count() + " button(s)");
        close.first().click();
        ui.pause(1500);
        s.enter("Cancellation remark", "#st-rem", "Automated test finished");
        String said = s.pressAndRead(s.dialogButton("Save"));
        s.check("Forcefully close the stock take", "Remark, Save, Yes", "A success message is shown", PurchaseUi.isSuccess(said) || said.toLowerCase().contains("cancel"), said + (s.serverSaid.isEmpty() ? "" : "; server: " + s.serverSaid));
        Locator after = s.stockTakes(InventorySteps.TAKE, number);
        String row = after.count() > 0 ? PurchaseUi.clean(after.first().innerText()) : "";
        s.check("The closed status is kept", "Search, look at " + number, "Its status is Cancelled", !row.isEmpty() && s.cell(0, after.first(), "Status").equalsIgnoreCase("Cancelled"), row.isEmpty() ? number + " is not listed" : row);
    }
}
