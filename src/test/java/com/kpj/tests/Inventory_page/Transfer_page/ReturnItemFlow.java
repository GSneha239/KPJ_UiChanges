package com.kpj.tests.Inventory_page.Transfer_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; Transfer &gt; Return Item on the new UI (/inventory/return-item/new). RETURNS A REAL ITEM. */
public class ReturnItemFlow extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public ReturnItemFlow() { super("Inventory_Transfer_ReturnItemFlow"); }

    public static void main(String[] args) { ReturnItemFlow t = new ReturnItemFlow(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private Locator transfers() {
        return s.dialog().locator("table").first().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("td:nth-child(3)")));
    }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Transfer - Return Item", "Inventory > Transfer > Return Item (/inventory/return-item)", "&#9888; Returns a real received item.");
        s.start("Return Item list", "/inventory/return-item");
        s.clickNew("Click New", "New", "/inventory/return-item/new", "The return form opens");
        String type = ui.choose("rin-type", 0);
        s.must("Select Type of return", "Choose the first type of return", "A type is selected", !type.isEmpty(), type);

        // returned from the store that received the transfer, back to the store that issued it
        String[][] pairs = { {InventorySteps.CENTRAL, InventorySteps.MAIN}, {InventorySteps.MAIN, InventorySteps.CENTRAL}, {"Outpatient Pharmacy", InventorySteps.MAIN}, {"Pharmay Store New", InventorySteps.MAIN} };
        String tried = "";
        boolean found = false;
        for (String[] pair : pairs) {
            String from = ui.choose("rin-fs", 0, pair[0]), to = ui.choose("rin-ts", 0, pair[1]);
            tried += from + " -> " + to + "; ";
            ui.button("Get issue").click();
            for (int i = 0; i < 16 && !s.dialogOpen(); i++) ui.pause(500);
            if (!s.dialogOpen()) continue;
            ui.pause(1000);
            s.dialogButton("Search").click();
            for (int i = 0; i < 16 && transfers().count() == 0; i++) ui.pause(700);
            if (transfers().count() > 0) { found = true; break; }
            s.dialogButton("Close").click();
            ui.pause(900);
        }
        s.must("Click Get issue and search", "Pick the stores, Get issue, Search", "Received transfers are listed", found, found ? transfers().count() + " transfer(s), stores " + tried : "No received transfer for: " + tried + ui.toastNow());

        // the list marks a row with an icon, not a checkbox; its items are listed below
        Locator items = s.dialog().locator("table").nth(1).locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[type=checkbox]:enabled")));
        for (int row = 0; row < Math.min(5, transfers().count()) && items.count() == 0; row++) {
            transfers().nth(row).locator("td").first().click();
            for (int i = 0; i < 10 && items.count() == 0; i++) ui.pause(700);
        }
        s.must("Select a transfer", "Click the first transfer", "Its items are listed", items.count() > 0, items.count() + " item(s) " + ui.toastNow());
        items.first().locator("input[type=checkbox]").first().click();
        ui.pause(800);
        s.closeAlert();
        s.answerYes();
        s.dialogButton("OK").click();
        for (int i = 0; i < 20 && s.dialogOpen(); i++) ui.pause(500);
        ui.pause(1500);
        Locator line = s.rows(0);
        s.must("Tick the item and click OK", "Tick, OK", "The item is listed on the return form", !s.dialogOpen() && line.count() > 0, line.count() > 0 ? PurchaseUi.clean(line.first().innerText()) : "No line. " + ui.toastNow() + " " + ui.popups());
        s.enter("Current return quantity", "main tbody input[aria-label*='eturn' i]", "1");
        s.enter("Remarks", "#rin-rem", "Automated return remarks");
        s.save("Click Save and verify the success message", "Save", true);
    }
}
