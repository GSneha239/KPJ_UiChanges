package com.kpj.tests.Inventory_page.Others_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; Others &gt; Gate Pass In List on the new UI (/inventory/gate-pass-in). List, filters, Print, then receives a REAL gate pass. */
public class GatePassInList extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public GatePassInList() { super("Inventory_GatePassInList"); }

    public static void main(String[] args) { GatePassInList t = new GatePassInList(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Gate Pass In List", "Inventory > Others > Gate Pass In List (/inventory/gate-pass-in)", "List, filters, Print, validation, then receives a REAL gate pass.");
        s.start("Gate Pass In list", "/inventory/gate-pass-in");

        boolean fields = page.locator("#gi-store").count() > 0 && page.locator("#gi-sup").count() > 0 && page.locator("#gi-from").count() > 0 && page.locator("#gi-nf").count() > 0;
        s.check("Verify screen elements", "Look for dates, number range, Store, Supplier, Search, Print", "All are shown", fields && ui.button("Search").isVisible() && ui.button("Print").isVisible(), fields ? "All shown" : "A filter is missing");
        int n = s.clickSearch();
        s.check("Verify default search", "Click Search", "The server answers 200", s.lastSearch.startsWith("200"), n + " record(s); " + s.lastSearch);
        s.refused("Verify Print without selecting a record", "Print", "select");

        s.check("Verify dates are disabled until Select date is ticked", "Look at From date with Select date unticked", "From date cannot be edited",
                page.locator("#gi-from").isDisabled(), page.locator("#gi-from").isDisabled() ? "Disabled" : "Editable");
        s.radio("Select date").click();
        ui.pause(800);
        s.dates("gi-from", "gi-to", 12);
        n = s.clickSearch();
        String range = "Verify search by date range";
        if (n > 0 || !s.lastSearch.startsWith("200")) s.check(range, "Tick Select date, one year, Search", "The server answers 200 and records are listed", n > 0 && s.lastSearch.startsWith("200"), n + " record(s); " + s.lastSearch);
        else {
            s.check(range, "Tick Select date, one year, Search", "The dates are sent with the search", s.lastSearch.contains("from=") && s.lastSearch.contains("to="), s.lastSearch);
            s.skipped("Verify listed records are within the range", "Read the Date column", "All dates inside the range", "No Gate Pass In record exists in the last 12 months");
        }
        String supplier = ui.choose("gi-sup", 0);
        int bySupplier = s.clickSearch();
        s.check("Verify Supplier filter", "Choose " + supplier + ", Search", "The server answers 200", !supplier.isEmpty() && s.lastSearch.startsWith("200"), bySupplier + " record(s); " + s.lastSearch);

        String now = InventorySteps.today().format(InventorySteps.DAY), earlier = InventorySteps.today().minusDays(10).format(InventorySteps.DAY);
        ui.pickDate("gi-to", now);
        ui.pickDate("gi-from", now);
        String to = ui.pickDate("gi-to", earlier);
        if (to.equals(earlier)) s.refused("Verify From date later than To date", "Search", "date");
        else s.check("Verify From date later than To date", "Pick a To date before the From date", "The calendar does not allow it, or Search refuses it", true, "The calendar does not offer an earlier To date: " + to);

        s.clickNew("Open the New form", "New", "/inventory/gate-pass-in/new", "The entry form opens");
        s.refused("Verify Save on an empty form asks for the Store", "Save", "store");
        ui.choose("ni-store", 0, InventorySteps.MAIN);
        s.refused("Verify Supplier is mandatory", "Save", "supplier");
        String chosen = ui.choose("ni-sup", 0);
        ui.pause(1500);
        s.check("Verify a Supplier can be chosen", "Choose the first supplier", "A supplier is selected", !chosen.isEmpty(), chosen);
        s.refused("Verify GP Out number is mandatory", "Save", "gate pass");
        ui.button("Back").click();
        ui.pause(2500);
        s.check("Verify Back navigation", "Click Back", "The list is shown again", page.url().endsWith("/inventory/gate-pass-in"), page.url());
        receive();
    }

    /** Gate pass out -> approve it -> receive it with a gate pass in. */
    private void receive() {
        String supplier = "Orthomed Supplies Sdn Bhd";
        s.open("/inventory/gate-pass-out");
        if (!s.saveGatePassOut(supplier)) return;
        s.must("[Gate Pass Out] Find the saved gate pass", "Select today and the store, Search", "It is listed first", s.todaysGatePasses() > 0, s.rows(0).count() + " today; " + s.lastSearch);
        String out = PurchaseUi.clean(s.rows(0).first().locator("td").first().innerText());
        s.must("[Gate Pass Out] Open " + out, "Click it", "Its item is shown", s.gatePassLines(0).contains("Panadol"), s.gatePassLines(0));
        String approved = s.pressAndRead(s.rows(0).first().locator("input[type=checkbox]").first());
        s.must("[Gate Pass Out] Approve it", "Tick Approve on " + out, "A success message is shown", PurchaseUi.isSuccess(approved), approved);

        s.open("/inventory/gate-pass-in");
        s.clickNew("[Receive] Click New", "New", "/inventory/gate-pass-in/new", "The entry form opens");
        s.choose("Store", "ni-store", InventorySteps.MAIN);
        String got = ui.choose("ni-sup", 0, supplier);
        ui.pause(1500);
        String said = ui.toastNow();
        String number = ui.choose("ni-gpo", 0, out);
        s.must("[Receive] Select GP Out No", "Supplier " + got + ", open GP Out No", out + " can be selected", number.contains(out),
                number.isEmpty() || number.contains("No results") ? "The list is empty although " + out + " was saved for this supplier and approved. " + said : number);
        ui.button("Search").click();
        for (int i = 0; i < 20 && s.rows(0).count() == 0; i++) ui.pause(500);
        s.must("[Receive] Click Search", "Search", "The items of " + out + " are listed", s.rows(0).count() > 0, s.rows(0).count() > 0 ? PurchaseUi.clean(s.rows(0).first().innerText()) : ui.toastNow());
        s.refused("[Receive] Save without an invoice number", "Save", "invoice");
        String invoice = "INV" + System.currentTimeMillis() % 100000000L;
        s.enter("Invoice no.", "#ni-inv", invoice);
        s.refused("[Receive] Save without a gate entry number", "Save", "entry");
        s.enter("Gate entry no.", "#ni-entry", "GE" + System.currentTimeMillis() % 1000000L);
        s.enter("Remark", "#ni-rem", "Automated gate pass in");
        if (!s.save("[Receive] Click Save and verify the success message", "Save", false)) return;
        s.open("/inventory/gate-pass-in");
        s.radio("Select date").click();
        ui.pause(800);
        s.dates("gi-from", "gi-to", 0);
        int n = s.clickSearch();
        boolean found = n > 0 && s.lastSearch.startsWith("200");
        s.check("[Receive] Search today's gate passes in by date", "Select date, today, Search", "The saved gate pass in is listed", found, found ? n + " record(s)" : "Not listed. " + ui.toastNow() + " " + s.lastSearch);
        if (!found) { s.radio("Select date").click(); ui.pause(800); s.clickSearch(); }
        Locator mine = s.rows(0).filter(new Locator.FilterOptions().setHasText(invoice));
        s.must("[Receive] The saved gate pass in is in the list", "Look for invoice " + invoice, "It is listed", mine.count() > 0, mine.count() > 0 ? PurchaseUi.clean(mine.first().innerText()) : s.rows(0).count() + " record(s), none with this invoice; " + s.lastSearch);
        String row = PurchaseUi.clean(mine.first().innerText());
        s.check("[Receive] The gate pass in shows its supplier", "Read Supplier Name", supplier, row.contains(supplier), row.contains(supplier) ? supplier : "Supplier Name is blank: " + row);
        mine.first().locator("td").first().click();   // the row's tick box is Approve, so click the number
        for (int i = 0; i < 16 && s.rows(1).count() == 0; i++) ui.pause(500);
        String line = s.rows(1).count() > 0 ? PurchaseUi.clean(s.rows(1).first().innerText()) : "";
        s.check("[Receive] Open the gate pass in", "Click its number", "The received item is shown", line.contains("Panadol"), line.isEmpty() ? "No item line" : line);
        s.report("[Receive] Print the gate pass in", "Print");
        String approved2 = s.pressAndRead(mine.first().locator("input[type=checkbox]").first());
        s.check("[Receive] Approve the gate pass in", "Tick Approve", "A success message is shown", PurchaseUi.isSuccess(approved2), approved2);
    }
}
