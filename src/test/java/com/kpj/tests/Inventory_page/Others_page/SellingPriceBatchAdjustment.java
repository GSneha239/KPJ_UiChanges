package com.kpj.tests.Inventory_page.Others_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;

/** Inventory &gt; Others &gt; Selling Price/Batch Adjustment on the new UI (/inventory/mrp-adjustment). SAVES A REAL ADJUSTMENT. */
public class SellingPriceBatchAdjustment extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public SellingPriceBatchAdjustment() { super("Inventory_Others_SellingPriceBatchAdjustment"); }

    public static void main(String[] args) { SellingPriceBatchAdjustment t = new SellingPriceBatchAdjustment(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Others - Selling Price/Batch Adjustment", "Inventory > Others > Selling Price/Batch Adjustment (/inventory/mrp-adjustment)", "&#9888; Saves a REAL selling price adjustment.");
        s.start("Selling Price/Batch Adjustment list", "/inventory/mrp-adjustment");
        s.clickNew("Click New", "New", "/inventory/mrp-adjustment/new", "The entry form opens");
        s.choose("Store", "mn-store", InventorySteps.MAIN);
        s.pickItem("Get items", "PH10000000");
        // one cent above the higher of the purchase rate and the current selling price; the screen refuses less than the rate
        java.math.BigDecimal highest = java.math.BigDecimal.ONE;
        for (String cell : page.locator("main tbody tr").first().locator("td").allInnerTexts()) {
            String number = cell.replace(",", "").trim();
            if (number.matches("\\d+(\\.\\d+)?")) highest = highest.max(new java.math.BigDecimal(number));
        }
        String next = highest.add(new java.math.BigDecimal("0.01")).toPlainString();
        s.enter("Adjustment selling price " + next, "main tbody input[aria-label*='djust' i]", next);
        s.enter("Remarks", "#mn-rem", "Automated price adjustment");
        s.save("Click Save and verify the success message", "Save", false);
    }
}
