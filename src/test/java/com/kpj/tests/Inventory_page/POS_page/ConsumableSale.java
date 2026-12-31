package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;

/** Inventory &gt; POS &gt; Consumable Sale on the new UI (/pharmacy/consumable). SAVES A REAL SALE. */
public class ConsumableSale extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public ConsumableSale() { super("Inventory_POS_ConsumableSale"); }

    public static void main(String[] args) { ConsumableSale t = new ConsumableSale(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - POS - Consumable Sale", "Inventory > POS > Consumable Sale (/pharmacy/consumable)", "&#9888; Saves a REAL consumable sale for a test patient.");
        s.start("Pharmacy Consumable", "/pharmacy/consumable");
        s.sellOneItem("pc", System.getProperty("consumablesale.mrn", "1100339415"), System.getProperty("consumablesale.item", "Panadol"), System.getProperty("consumablesale.qty", "2"));
        s.save("Save the consumable sale and verify the success message", "Save", true);
    }
}
