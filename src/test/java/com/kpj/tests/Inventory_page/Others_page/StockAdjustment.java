package com.kpj.tests.Inventory_page.Others_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; Others &gt; Stock Adjustment List on the new UI (/inventory/stock-adjustment). SAVES AND APPROVES ONE REAL ADJUSTMENT. */
public class StockAdjustment extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public StockAdjustment() { super("Inventory_Others_Stock Adjustment List"); }

    public static void main(String[] args) { StockAdjustment t = new StockAdjustment(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Others - Stock Adjustment List", "Inventory > Others > Stock Adjustment (/inventory/stock-adjustment)", "List, filters, Print, validation, then saves and approves ONE REAL stock adjustment.");
        s.start("Stock Adjustment list", "/inventory/stock-adjustment");

        boolean fields = page.locator("#sa-from").count() > 0 && page.locator("#sa-to").count() > 0 && page.locator("#sa-store").count() > 0 && page.locator("#sa-lvl").count() > 0;
        s.check("Verify screen elements", "Look for dates, Store, Approval level, Search, Print", "All are shown", fields && ui.button("Search").isVisible() && ui.button("Print").isVisible(), fields ? "All shown" : "A filter is missing");
        s.refused("Verify Print without selecting a record", "Print", "select");

        s.dates("sa-from", "sa-to", 12);
        int all = s.clickSearch();
        s.check("Verify search by date range", "One year of dates, Search", "Stock adjustments are listed", all > 0, all + " record(s); " + s.lastSearch);
        for (String status : new String[]{"Pending", "Approved", "Cancelled", "All"}) {
            s.radio(status).click();
            int n = s.clickSearch();
            s.check("Verify status filter " + status, "Select " + status + ", Search", "The server answers and the list is shown", s.lastSearch.startsWith("200"), n + " record(s); " + s.lastSearch);
        }
        int n = s.clickSearch();
        if (n > 0) {
            s.selectAndVerify(s.rows(0).first());
            s.report("Verify print with a selected record", "Print");
        } else s.skipped("Verify row selection and print", "Select a record", "Details and report", "No record in one year");

        String today = InventorySteps.today().format(InventorySteps.DAY), earlier = InventorySteps.today().minusDays(10).format(InventorySteps.DAY);
        ui.pickDate("sa-to", today);
        ui.pickDate("sa-from", today);
        String to = ui.pickDate("sa-to", earlier);
        if (to.equals(earlier)) s.refused("Verify From Date later than To Date", "Search", "date");
        else s.check("Verify From Date later than To Date", "Pick a To date before the From date", "The calendar does not allow it, or Search refuses it", true, "The calendar does not offer an earlier To date: " + to);

        s.clickNew("Open the New form", "New", "/inventory/stock-adjustment/new", "The entry form opens");
        s.refused("Verify Save on an empty form", "Save", "item");
        adjust();
    }

    /** Saves an adjustment of one unit, finds it in the list, prints it and approves it at level 1. */
    private void adjust() {
        s.choose("Store", "sn-store", InventorySteps.MAIN);
        s.pickItem("Get items", "PH10000000");
        s.enter("Adjustment quantity", "main tbody input[aria-label^='Adjustment quantity' i]", "1");
        s.refused("[New] Save without a reason", "Save", "reason");
        String reason = s.lineChoice(page.locator("main tbody p-select[aria-label^='Reason for']"), "");
        s.must("[New] Select the reason", "Choose the first reason of the item line", "A reason is selected", !reason.isEmpty(), reason.isEmpty() ? "No reason could be picked" : reason);
        String remark = "Automated adjustment " + System.currentTimeMillis() % 100000000L;
        s.enter("Remark", "#sn-rem", remark);
        if (!s.save("[New] Click Save and verify the success message", "Save", false)) return;

        s.open("/inventory/stock-adjustment");
        s.dates("sa-from", "sa-to", 0);
        s.clickSearch();
        Locator mine = s.rows(0).filter(new Locator.FilterOptions().setHasText(remark));
        s.must("Find the saved adjustment", "Today, Search, look for the remark \"" + remark + "\"", "It is listed", mine.count() > 0, mine.count() > 0 ? PurchaseUi.clean(mine.first().innerText()) : s.rows(0).count() + " record(s), none with this remark; " + s.lastSearch);
        String number = PurchaseUi.clean(mine.first().locator("td").nth(1).innerText());
        s.selectAndVerify(mine.first());
        s.report("Print the saved adjustment", "Print");
        String said = approve(mine.first().locator("td").nth(5).locator("input, button").first());
        s.check("Approve the saved adjustment", "Tick Approved on " + number + ", Approve", "A success message is shown", PurchaseUi.isSuccess(said), said);
        s.radio("Approved").click();
        s.clickSearch();
        boolean listed = s.rows(0).filter(new Locator.FilterOptions().setHasText(number)).count() > 0;
        s.check("The approved adjustment is listed under Approved", "Select Approved, Search", number + " is listed", listed, listed ? number + " is listed" : number + " is not among " + s.rows(0).count() + " record(s)");
    }

    /** Clicks the row's approve control and confirms with Approve; returns the message. */
    private String approve(Locator control) {
        control.click();
        ui.pause(1500);
        Locator yes = page.locator("[role=alertdialog]:visible button, [role=dialog]:visible button")
                .filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*Approve\\s*$")));
        return yes.count() == 0 ? "No confirmation opened. " + ui.toastNow() : s.pressAndRead(yes.last());
    }
}
