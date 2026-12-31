package com.kpj.tests.Inventory_page.Others_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;


/** Inventory &gt; Others &gt; Stock Movement Screen on the new UI. SAVES ONE REAL stock adjustment (+1) and checks that its movement is listed. */
public class StockMovementScreen extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public StockMovementScreen() { super("Inventory_Others_Stock movement"); }

    public static void main(String[] args) { StockMovementScreen t = new StockMovementScreen(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private static final String ROUTE = "/inventory/stock-movement";

    private void steps() {
        meta("Inventory - Others - Stock movement", "Inventory > Others > Stock Movement Screen (" + ROUTE + ")", "&#9888; Two months of movements, filter, exports, View; SAVES ONE REAL stock adjustment (+1) and looks for its movement.");
        s.start("Stock Movement Screen", ROUTE);
        // a real movement is made first, so it is saved even when the list below cannot be read
        String remark = "Automated movement " + System.currentTimeMillis() % 100000000L;
        String number = s.adjustmentFor(3, remark);
        Locator mine = s.adjustment(3, "Pending", number);
        s.must("[Prepare] The adjustment waits on level 3", "Today, Pending, Search", number + " is listed", mine.count() > 0, mine.count() + " row(s); " + s.lastSearch);
        String said = s.approveAdjustment(mine.first());
        s.must("[Prepare] Approve it, the stock changes", "Approve " + number + " at level 3", "A success message is shown", PurchaseUi.isSuccess(said), said + (s.serverSaid.isEmpty() ? "" : "; server: " + s.serverSaid));
        s.must("Open Stock Movement again", "Open " + ROUTE, "The screen is shown", s.open(ROUTE), page.url());
        s.dates("sm-from", "sm-to", 2);
        s.choose("Store", "sm-store", InventorySteps.MAIN);
        int n = s.clickSearch(), months = 2;
        s.check("Search two months of movements", InventorySteps.MAIN + ", two months, Search", "The movements are listed", n > 0 && s.lastSearch.startsWith("200"), n + " record(s); " + s.lastSearch + " " + ui.toastNow());
        if (n == 0) {   // the other steps go on with today only
            months = 0;
            s.dates("sm-from", "sm-to", 0);
            n = s.clickSearch();
        }
        if (n == 0) {
            s.skipped("Rows, filter, exports, View and the movement of " + number, "Read the listed movements", "They are checked on the listed rows", "Search lists nothing, for today either: " + s.lastSearch + " " + ui.toastNow());
            return;
        }
        java.time.LocalDate from = InventorySteps.today().minusMonths(months), to = InventorySteps.today();
        int complete = 0, outside = 0, other = 0;
        for (int i = 0; i < Math.min(n, 25); i++) {
            Locator row = s.rows(0).nth(i);
            if (!s.cell(0, row, "Item Name").isEmpty() && !s.cell(0, row, "Transaction No").isEmpty()) complete++;
            java.util.regex.Matcher day = java.util.regex.Pattern.compile("\\d{2}/\\d{2}/\\d{4}").matcher(s.cell(0, row, "Transaction Date"));
            if (!day.find()) outside++;
            else { java.time.LocalDate d = java.time.LocalDate.parse(day.group(), InventorySteps.DAY); if (d.isBefore(from) || d.isAfter(to)) outside++; }
            if (!(s.cell(0, row, "From Store") + s.cell(0, row, "To Store")).contains(InventorySteps.MAIN)) other++;
        }
        String first = PurchaseUi.clean(s.rows(0).first().innerText());
        s.check("Every row names an item and a transaction", "Read the first " + Math.min(n, 25) + " rows", "Item Name and Transaction No are filled", complete == Math.min(n, 25), complete + " complete; first: " + first);
        s.check("The rows are inside the date range", "Read Transaction Date", "All between the two dates", outside == 0, outside + " row(s) outside the range");
        s.check("The rows belong to the store", "Read From Store and To Store", "All show " + InventorySteps.MAIN, other == 0, other + " row(s) of other stores only");

        Locator filter = page.locator("main input[placeholder*='Filter' i], main input[aria-label*='Filter' i]").first();
        String code = s.cell(0, s.rows(0).first(), "Item Code");
        ui.fill(filter, code);
        ui.pause(1500);
        int left = s.rows(0).count(), wrong = 0;
        for (int i = 0; i < Math.min(left, 25); i++) if (!PurchaseUi.clean(s.rows(0).nth(i).innerText()).contains(code)) wrong++;
        s.check("Filter rows", "Type " + code, "Only rows with it are left", left > 0 && wrong == 0, left + " row(s) left, " + wrong + " without " + code);
        ui.fill(filter, "");
        ui.pause(1000);
        for (String export : new String[]{"Copy", "CSV", "Excel", "PDF", "Print"}) {
            String got = ui.reaction(ui.button(export));
            s.check("Export " + export, "Click " + export, "A file, a tab or a message comes", !got.isEmpty(), got);
            ui.closeOtherTabs();
        }
        view(s.rows(0).first());

        // the movement made at the start
        s.open(ROUTE);
        s.dates("sm-from", "sm-to", 0);
        s.choose("Store", "sm-store", InventorySteps.MAIN);
        s.clickSearch();
        ui.fill(page.locator("main input[placeholder*='Filter' i], main input[aria-label*='Filter' i]").first(), number);
        ui.pause(1500);
        Locator moved = s.rows(0).filter(new Locator.FilterOptions().setHasText(number));
        s.check("The movement of this run is listed", "Today, " + InventorySteps.MAIN + ", Search, filter " + number, "The adjustment is listed with its quantity", moved.count() > 0,
                moved.count() > 0 ? PurchaseUi.clean(moved.first().innerText()) : number + " is not listed; " + s.lastSearch);
    }

    /** View opens the transaction of the row in a new tab. */
    private void view(Locator row) {
        String text = PurchaseUi.clean(row.innerText());
        int tabs = page.context().pages().size();
        row.locator("button, a").filter(new Locator.FilterOptions().setHasText("View")).first().click();
        for (int i = 0; i < 24 && page.context().pages().size() == tabs && ui.toastNow().isEmpty(); i++) ui.pause(500);
        boolean opened = page.context().pages().size() > tabs;
        String at = "";
        if (opened) {
            com.microsoft.playwright.Page tab = page.context().pages().get(page.context().pages().size() - 1);
            try { tab.waitForLoadState(); tab.waitForTimeout(2500); at = tab.url(); } catch (Exception e) { at = PurchaseUi.firstLine(e); }
        }
        s.check("View a movement", "Click View on " + text, "Its transaction opens in a new tab", opened && !at.isEmpty() && !at.equals("about:blank"), opened ? at : "Nothing opened. " + ui.toastNow());
        ui.closeOtherTabs();
    }
}
