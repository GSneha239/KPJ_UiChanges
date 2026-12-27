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
        meta("Inventory - Transfer - Transfer", "Inventory > Transfer > Transfer (/inventory/issue-to-store)", "&#9888; Marks TWO REAL indent items (unavailable, close), then prints from the list.");
        s.start("Transfer list", "/inventory/issue-to-store");
        mark("[Mark Unavailable]", "Mark unavailable");
        mark("[Mark Close]", "Mark close");

        s.must("[Print] Return to the Transfer list", "Open the list", "The list is shown", s.open("/inventory/issue-to-store"), page.url());
        s.dates("its-from", "its-to", 12);
        s.searchStep();
        s.selectAndVerify(s.rows(0).first());
        s.report("[Print] Click Print and verify the report", "Print");
        s.report("[Patient Print] Click Patient print and verify the report", "Patient print");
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
