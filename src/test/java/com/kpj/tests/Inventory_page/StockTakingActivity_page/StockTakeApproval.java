package com.kpj.tests.Inventory_page.StockTakingActivity_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; Stock Taking Activity &gt; Stock Take Approval on the new UI. SAVES ONE REAL stock take counted exactly as in the system (no stock changes) and APPROVES it. */
public class StockTakeApproval extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public StockTakeApproval() { super("Inventory_StockTaking_StockTakeApproval"); }

    public static void main(String[] args) { StockTakeApproval t = new StockTakeApproval(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Stock Take Approval", "Inventory > Stock Taking Activity > Stock Take Approval (/inventory/stock-take-approval)", "&#9888; SAVES ONE REAL stock take counted exactly as in the system (no stock changes) and APPROVES it.");
        s.start("Stock Take Approval", "/inventory/stock-take-approval");
        s.must("[Prepare] Open Stock Take", "Open " + InventorySteps.TAKE, "The list is shown", s.open(InventorySteps.TAKE), page.url());
        String number = s.stockTake("[Prepare] ", "Automated approval " + System.currentTimeMillis() % 100000000L, 0);

        String route = "/inventory/stock-take-approval";
        Locator mine = s.stockTakes(route, number);
        s.must("Select store and click Search", InventorySteps.MAIN + ", today, Search", number + " waits for approval", mine.count() > 0,
                mine.count() > 0 ? PurchaseUi.clean(mine.first().innerText()) : number + " is not among " + s.rows(0).count() + " record(s); " + s.lastSearch);
        s.selectAndVerify(mine.first());
        s.report("Click Print and verify the PDF", "Print");

        mine.first().locator("input[type=checkbox]").first().click();
        ui.pause(1500);
        s.must("Tick Approve", "Tick the approval box of " + number, "The screen asks to confirm", s.dialogOpen() || page.locator("[role=alertdialog]:visible").count() > 0, ui.popups() + " " + ui.toastNow());
        Locator yes = page.locator("[role=alertdialog]:visible button, [role=dialog]:visible button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*Approve\\s*$")));
        String said = s.pressAndRead(yes.last());
        s.check("Approve the stock take", "Click Approve", "A success message is shown", PurchaseUi.isSuccess(said), said + (s.serverSaid.isEmpty() ? "" : "; server: " + s.serverSaid));
        Locator after = s.stockTakes(InventorySteps.TAKE, number);
        String row = after.count() > 0 ? PurchaseUi.clean(after.first().innerText()) : "";
        s.check("The approval is kept", "Stock Take list, look at " + number, "Its status is Approved", !row.isEmpty() && s.cell(0, after.first(), "Status").equalsIgnoreCase("Approved"), row.isEmpty() ? number + " is not listed" : row);
    }
}
