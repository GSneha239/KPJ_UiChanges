package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;

/** Inventory &gt; POS &gt; Pharmacy Sale Order/Consignment on the new UI (/pharmacy/sale-order). SAVES A REAL SALE ORDER. */
public class PharmacySaleOrder extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public PharmacySaleOrder() { super("Inventory_POS_Pharmacy Sale Order - Consignment Sale"); }

    public static void main(String[] args) { PharmacySaleOrder t = new PharmacySaleOrder(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - POS - Pharmacy Sale Order /Consignment Sale", "Inventory > POS > Pharmacy Sale Order/Consignment (/pharmacy/sale-order)", "&#9888; Saves a REAL sale order for a test patient.");
        s.start("Pharmacy Sale Order", "/pharmacy/sale-order");
        s.sellOneItem("so", System.getProperty("pharmacysaleorder.mrn", "1100339490"), System.getProperty("pharmacysaleorder.item", "Panadol"), System.getProperty("pharmacysaleorder.qty", "2"));
        s.save("Save the sale order and verify the success message", "Save", false);
    }
}
