package com.kpj.tests.Inventory_page.Transfer_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;

/** Inventory &gt; Transfer &gt; Transfer (Issue To Store) on the new UI: Mark unavailable, Mark close, Print, Patient print. MARKS REAL INDENT ITEMS. */
public class Transfer extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public Transfer() { super("Inventory_Transfer_Transfer"); }

    public static void main(String[] args) { Transfer t = new Transfer(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Transfer - Transfer", "Inventory > Transfer > Transfer (/inventory/issue-to-store)", "&#9888; Transfers REAL stock (1 unit) to Pharmacy (Central), marks TWO REAL indent items (unavailable, close), then prints from the list.");
        s.start("Transfer list", "/inventory/issue-to-store");
        transfer();
        mark("[Mark Unavailable]", "Mark unavailable");
        mark("[Mark Close]", "Mark close");

        s.must("[Print] Return to the Transfer list", "Open the list", "The list is shown", s.open("/inventory/issue-to-store"), page.url());
        s.dates("its-from", "its-to", 12);
        s.searchStep();
        s.selectAndVerify(s.rows(0).first());
        s.report("[Print] Click Print and verify the report", "Print");
        s.report("[Patient Print] Click Patient print and verify the report", "Patient print");
    }

    /** How many transfers of today the list shows; the list is left open. */
    private int todaysTransfers(String name) {
        s.open("/inventory/issue-to-store");
        s.dates("its-from", "its-to", 0);
        int n = s.clickSearch();
        s.check(name, "Today, Search", "The server answers", s.lastSearch.startsWith("200"), n + " transfer(s); " + s.lastSearch);
        return n;
    }

    /** Transfers one unit of an indent's item; without an indent when none can be used. */
    private void transfer() {
        int before = todaysTransfers("[Transfer] Transfers of today before");
        s.clickNew("[Transfer] Click New", "New", "/inventory/issue-to-store/new", "The form opens");
        s.choose("Issuing store", "ie-fs", InventorySteps.MAIN);
        s.choose("Requesting store", "ie-ts", InventorySteps.CENTRAL);
        if (!itemOfIndent()) {
            if (s.dialogOpen()) { s.dialogButton("Close").click(); ui.pause(900); }
            s.radio("Without indent").click();
            ui.pause(800);
            s.pickItem("Get items", "PH10000000");
        }
        s.enter("Issued quantity", "main tbody input[aria-label^='Current transfer qty']", "1");
        if (ui.chosen("ie-cb").isEmpty() || ui.chosen("ie-cb").toLowerCase().contains("select")) ui.choose("ie-cb", 0);
        s.enter("Remarks", "#ie-rm", "Automated transfer remarks");
        if (!s.save("[Transfer] Click Save and verify the success message", "Save", false)) return;
        int after = todaysTransfers("[Transfer] Transfers of today after");
        String row = after > 0 ? com.kpj.pages.newui.PurchaseUi.clean(s.rows(0).first().innerText()) : "";
        s.check("[Transfer] The new transfer is listed", "Search again", (before + 1) + " transfer(s)", after == before + 1, before + " before, " + after + " now; first: " + row);
    }

    /** Get indent: takes an item of an indent, with its batch, into the form. */
    private boolean itemOfIndent() {
        ui.button("Get indent").click();
        for (int i = 0; i < 20 && !s.dialogOpen(); i++) ui.pause(500);
        if (!s.check("[Transfer] Click Get indent", "Get indent", "The indent popup opens", s.dialogOpen(), s.dialogOpen() ? "Popup open" : ui.popups())) return false;
        ui.pause(1000);
        s.dialogButton("Search").click();
        for (int i = 0; i < 30 && s.indentsListed() == 0; i++) ui.pause(700);
        if (s.indentsListed() == 0) { s.skipped("[Transfer] Take an indent's item", "Tick an indent and its item", "The item is on the form", "No indent is listed; the transfer is made without an indent"); return false; }
        String item = s.tickIndentItem(new java.util.HashSet<>(), true);
        s.check("[Transfer] Tick an indent and its item", "Tick an indent, then an item", "The item's batches are listed", !item.isEmpty() && s.storesCleared.isEmpty(),
                item.isEmpty() || !s.storesCleared.isEmpty() ? "The batch list stays empty: ticking the indent changes the popup's stores to " + s.storesCleared + ". " + s.batchError : item);
        if (item.isEmpty()) return false;
        boolean taken = s.takeBatch() && page.locator("main tbody input[aria-label^='Current transfer qty']").count() > 0;
        return s.check("[Transfer] Tick the batch and click OK", "Tick the batch, OK", "The item is on the form", taken, taken ? item : "Not added. " + ui.toastNow() + " " + ui.popups());
    }

    /** Items already marked in this run: each button gets an item of its own. */
    private final java.util.Set<String> marked = new java.util.HashSet<>();

    private void mark(String flow, String button) {
        s.open("/inventory/issue-to-store");
        s.clickNew(flow + " Click New", "New", "/inventory/issue-to-store/new", "The form opens");
        s.choose("Issuing store", "ie-fs", InventorySteps.MAIN);
        s.choose("Requesting store", "ie-ts", InventorySteps.CENTRAL);
        ui.button("Get indent").click();
        for (int i = 0; i < 20 && !s.dialogOpen(); i++) ui.pause(500);
        s.must(flow + " Click Get indent", "Get indent", "The indent search popup opens", s.dialogOpen(), s.dialogOpen() ? "Popup open" : ui.popups());
        ui.pause(1000);
        s.dialogButton("Search").click();
        for (int i = 0; i < 30 && s.indentsListed() == 0; i++) ui.pause(700);
        s.must(flow + " Click Search in the popup", "Search", "Indents are listed", s.indentsListed() > 0, s.indentsListed() + " indent(s) " + ui.toastNow());
        String item = s.tickIndentItem(marked, false);
        s.must(flow + " Tick one item", "Tick an indent, then one of its items" + (marked.isEmpty() ? "" : " (not the one marked before)"), "The item is ticked", !item.isEmpty(), item.isEmpty() ? "No other indent item is listed" : item);
        marked.add(item);
        String toast = s.pressAndRead(s.dialogButton(button));
        boolean ok = toast.toLowerCase().contains("successfully") && !toast.contains("Error");   // "Not Available update Successfully" is a success
        s.check(flow + " Click " + button + " and verify the success message", button + " for " + item, "Only a success message is shown", ok,
                toast.isEmpty() ? "No message is shown; server: " + s.serverSaid : (!ok && toast.contains("Error") ? "A red Error popup is shown together with the success message: " : "") + toast.substring(0, Math.min(120, toast.length())));
    }
}
