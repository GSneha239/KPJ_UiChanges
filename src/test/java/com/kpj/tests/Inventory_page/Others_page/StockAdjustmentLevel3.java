package com.kpj.tests.Inventory_page.Others_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; Others &gt; Stock Adjustment Level 3 on the new UI. SAVES TWO REAL ADJUSTMENTS: one is approved at level 3, one is rejected there. */
public class StockAdjustmentLevel3 extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public StockAdjustmentLevel3() { super("Inventory_Others_StockAdjustmentLevel3"); }

    public static void main(String[] args) { StockAdjustmentLevel3 t = new StockAdjustmentLevel3(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Stock Adjustment Level 3", "Inventory > Others > Stock Adjustment Level 3 (/inventory/stock-adjustment-level3)", "&#9888; List, filters, Print, then saves TWO REAL adjustments: one is approved at level 3, the other is rejected.");
        s.start("Stock Adjustment Level 3", "/inventory/stock-adjustment-level3");
        s.adjustmentList("Pending", "Approved", "Rejected", "All");
        approve();
        reject();
    }

    /** Our adjustment on level 3; the test stops when it is not there. */
    private Locator waiting(String number) {
        Locator mine = s.adjustment(3, "Pending", number);
        s.must("The adjustment waits on level 3", "Today, Pending, Search", number + " is listed", mine.count() > 0,
                mine.count() > 0 ? PurchaseUi.clean(mine.first().innerText()) : number + " is not among " + s.rows(0).count() + " record(s); " + s.lastSearch);
        s.selectAndVerify(mine.first());
        return mine.first();
    }

    private void approve() {
        String number = s.adjustmentFor(3, "Automated level 3 " + System.currentTimeMillis() % 100000000L);
        Locator mine = waiting(number);
        s.report("Print the adjustment", "Print");
        String said = s.approveAdjustment(mine);
        if (!s.check("[Approve] Approve at level 3", "Click Approve on " + number + ", Approve", "A success message is shown", PurchaseUi.isSuccess(said), said + (s.serverSaid.isEmpty() ? "" : "; server: " + s.serverSaid))) return;
        listed("[Approve] It is listed under Approved", "Approved", number);
    }

    private void reject() {
        String number = s.adjustmentFor(3, "Automated reject " + System.currentTimeMillis() % 100000000L);
        Locator mine = waiting(number);
        Locator button = mine.locator("button:text-is('Reject')");
        s.must("[Reject] Click Reject", "Click Reject on " + number, "The Reject Stock Adjustment popup opens", openReject(button), s.dialogOpen() ? "Popup open" : "Not opened. " + ui.toastNow());

        s.dialogButton("OK").click();
        String asked = "";
        for (int i = 0; i < 12 && asked.isEmpty(); i++) { ui.pause(400); asked = ui.toastNow(); }
        s.check("[Reject] OK without a remark", "Click OK with the remark empty", "A message asks for the remark", asked.toLowerCase().contains("remark"), asked.isEmpty() ? "No message" : asked);

        String why = "Automated rejection";
        ui.fill(page.locator("#sar-t"), why);
        String said = s.pressAndRead(s.dialogButton("OK"));
        if (!s.check("[Reject] Enter the remark and click OK", "Remark " + why + ", OK", "A success message is shown", PurchaseUi.isSuccess(said), said + (s.serverSaid.isEmpty() ? "" : "; server: " + s.serverSaid))) return;
        String row = listed("[Reject] It is listed under Rejected", "Rejected", number);
        s.check("[Reject] The rejection remark is shown", "Look at Rejection Remark", why, row.contains(why), row);
    }

    private boolean openReject(Locator button) {
        if (button.count() == 0) return false;
        button.first().click();
        for (int i = 0; i < 16 && !s.dialogOpen(); i++) ui.pause(500);
        return s.dialogOpen();
    }

    private String listed(String step, String status, String number) {
        Locator row = s.adjustment(3, status, number);
        String text = row.count() > 0 ? PurchaseUi.clean(row.first().innerText()) : "";
        s.check(step, status + ", Search", number + " is listed", !text.isEmpty(), text.isEmpty() ? number + " is not among " + s.rows(0).count() + " record(s)" : text);
        return text;
    }
}
