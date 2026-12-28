package com.kpj.tests.Inventory_page.Others_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; Others &gt; Stock Adjustment Level 2 on the new UI. SAVES ONE REAL ADJUSTMENT and approves it at level 1 and level 2. */
public class StockAdjustmentLevel2 extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public StockAdjustmentLevel2() { super("Inventory_Others_StockAdjustmentLevel2"); }

    public static void main(String[] args) { StockAdjustmentLevel2 t = new StockAdjustmentLevel2(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Stock Adjustment Level 2", "Inventory > Others > Stock Adjustment Level 2 (/inventory/stock-adjustment-level2)", "&#9888; List, filters, Print, then saves ONE REAL adjustment, approves it at level 1 and at level 2.");
        s.start("Stock Adjustment Level 2", "/inventory/stock-adjustment-level2");
        s.adjustmentList("Pending", "Approved", "All");

        String remark = "Automated level 2 " + System.currentTimeMillis() % 100000000L;
        String number = s.adjustmentFor(2, remark);
        Locator mine = s.adjustment(2, "Pending", number);
        s.must("The adjustment waits on level 2", "Today, Pending, Search", number + " is listed", mine.count() > 0,
                mine.count() > 0 ? PurchaseUi.clean(mine.first().innerText()) : number + " is not among " + s.rows(0).count() + " record(s); " + s.lastSearch);
        s.selectAndVerify(mine.first());
        s.report("Print the adjustment", "Print");
        String said = s.approveAdjustment(mine.first());
        if (!s.check("Approve at level 2", "Click Approve on " + number + ", Approve", "A success message is shown", PurchaseUi.isSuccess(said), said + (s.serverSaid.isEmpty() ? "" : "; server: " + s.serverSaid))) return;

        Locator after = s.adjustment(2, "All", number);
        String row = after.count() > 0 ? PurchaseUi.clean(after.first().innerText()) : "";
        boolean open = after.count() > 0 && after.first().locator("button:text-is('Approve')").count() > 0;
        s.check("The approval is kept", "All, Search, look at " + number, "It is listed and cannot be approved at level 2 again", !row.isEmpty() && !open, row.isEmpty() ? number + " is not listed any more" : row);
    }
}
