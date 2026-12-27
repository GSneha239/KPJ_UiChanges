package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;

/** Inventory &gt; POS &gt; Sale Work Order on the new UI (/pharmacy/sale-work-order): search, pick a work order and a drug, Print, Print Drug Label. */
public class SaleWorkOrder extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public SaleWorkOrder() { super("Inventory_POS_SaleWorkOrder"); }

    public static void main(String[] args) { SaleWorkOrder t = new SaleWorkOrder(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - POS - Sale Work Order", "Inventory > POS > Sale Work Order (/pharmacy/sale-work-order)", "Search by date range, select a work order, tick a drug, Print and Print Drug Label.");
        s.start("Sale Work Order", "/pharmacy/sale-work-order");
        ui.choose("wo-store", 0, InventorySteps.MAIN);
        s.dates("wo-from", "wo-to", 12);
        s.searchStep();
        s.selectAndVerify(s.rows(0).first());
        s.rows(1).first().locator("input[type=checkbox]").first().click();
        ui.pause(1000);
        s.check("Tick the drug in Drug Details", "Tick the first drug", "The drug is ticked", s.rows(1).first().locator("input[type=checkbox]").first().isChecked(), PurchaseUi.clean(s.rows(1).first().innerText()));
        s.report("Click Print and verify the PDF", "Print");
        s.report("Click Print Drug Label and verify the PDF", "Print Drug Label");
    }
}
