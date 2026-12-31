package com.kpj.tests.Inventory_page.Others_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; Others &gt; Write Off on the new UI (/inventory/write-off). SAVES A REAL WRITE-OFF. */
public class WriteOff extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public WriteOff() { super("Inventory_Others_WriteOff"); }

    public static void main(String[] args) { WriteOff t = new WriteOff(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Others - Write Off", "Inventory > Others > Write Off (/inventory/write-off)", "&#9888; Saves a REAL write-off of one unit.");
        s.start("Write Off list", "/inventory/write-off");
        s.clickNew("Click New", "New", "/inventory/write-off/new", "The entry form opens");
        s.choose("Store", "wn-store", InventorySteps.MAIN);
        s.pickItem("Search items", "PH10000000");
        s.enter("Write-off quantity", "main tbody input[aria-label*='rite' i]", "1");
        Locator reason = page.locator("main tbody p-select, main tbody select").first();
        String picked = "";
        if (reason.count() > 0) {
            reason.click();
            ui.pause(1500);
            Locator option = page.locator("[role=option]:visible").filter(new Locator.FilterOptions().setHasNotText("Select"));
            if (option.count() > 0) { picked = option.first().innerText().trim(); option.first().click(); }
            else if (page.locator("main tbody select").count() > 0) { page.locator("main tbody select").first().selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(1)); picked = "first reason"; }
            ui.pause(600);
        }
        s.must("Select the reason of write-off", "Choose the first reason", "A reason is selected", !picked.isEmpty(), picked.isEmpty() ? "No reason could be picked" : picked);
        s.enter("Justification", "#wn-just", "Automated write off test");
        s.save("Click Save and verify the success message", "Save", false);
    }
}
