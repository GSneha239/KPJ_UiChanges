package com.kpj.tests.Inventory_page.Transfer_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;

/** Inventory &gt; Transfer &gt; Cross Location Transfer on the new UI (/inventory/cross-location-sale). SAVES A REAL TRANSFER. */
public class CrossLocationTransfer extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public CrossLocationTransfer() { super("Inventory_Transfer_CrossLocationTransfer"); }

    public static void main(String[] args) { CrossLocationTransfer t = new CrossLocationTransfer(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    /** Get indent, Search, tick an indent, its item and a batch, OK; false when the item is not on the form. */
    private boolean fromIndent() {
        s.radio("Indent number").click();
        ui.pause(600);
        ui.button("Get indent").click();
        for (int i = 0; i < 20 && !s.dialogOpen(); i++) ui.pause(500);
        s.must("Click Get indent", "Get indent", "The indent popup opens", s.dialogOpen(), s.dialogOpen() ? "Popup open" : ui.toastNow() + " " + ui.popups());
        ui.pause(1000);
        s.dialogButton("Search").click();
        for (int i = 0; i < 30 && s.indentsListed() == 0; i++) ui.pause(700);
        if (!s.check("Search the indents", "Search", "Indents are listed", s.indentsListed() > 0, s.indentsListed() + " indent(s) " + ui.toastNow())) return false;
        String item = s.tickIndentItem(new java.util.HashSet<>(), true);
        s.check("Tick an indent and its item", "Tick an indent, then an item", "The item's batches are listed", !item.isEmpty() && s.storesCleared.isEmpty(),
                item.isEmpty() || !s.storesCleared.isEmpty() ? "Item batch list stays empty and no message is shown: ticking the indent changes the popup's stores to " + s.storesCleared + ". " + s.batchError : item);
        if (!s.storesCleared.isEmpty() && !s.check("Select the popup's stores again and tick the item", "Requesting store, Issuing store, tick the item", "The item's batches are listed", !item.isEmpty(), item)) return false;
        if (item.isEmpty()) return false;
        boolean taken = s.takeBatch() && s.rows(0).count() > 0;
        return s.check("Tick the batch and click OK", "Tick the batch, tick it under Selected Item, OK", "The item is on the form", taken, taken ? PurchaseUi.clean(s.rows(0).first().innerText()) : "Not added. " + ui.toastNow() + " " + ui.popups());
    }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Cross Location Transfer", "Inventory > Transfer > Cross Location Transfer (/inventory/cross-location-sale)", "&#9888; Transfers real stock to a store of another location.");
        s.start("Cross Location Transfer list", "/inventory/cross-location-sale");
        s.clickNew("Click New", "New", "/inventory/cross-location-sale/new", "The transfer form opens");
        String from = ui.choose("cn-fs", 0, InventorySteps.MAIN), to = ui.choose("cn-ts", 0, InventorySteps.CENTRAL);
        s.must("Select From store and To store", "Issuing store and requesting store", "Both are selected", !from.isEmpty() && !to.isEmpty(), from + " -> " + to);
        if (!fromIndent()) {
            // the indent cannot be transferred: the transfer itself is still tried, without an indent
            if (s.dialogOpen()) { s.dialogButton("Close").click(); ui.pause(900); }
            s.radio("Without indent").click();
            ui.pause(800);
            s.pickItem("Get items", "PH10000000");
        }
        s.enter("Quantity", "main tbody input[aria-label^='Quantity' i]", "1");
        s.enter("Remarks", "#cn-rem", "Automated cross location remarks");
        s.save("Click Save and verify the success message", "Save", false);   // saving opens no report on this screen
    }
}
