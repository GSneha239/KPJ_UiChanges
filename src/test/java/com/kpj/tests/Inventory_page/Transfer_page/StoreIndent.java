package com.kpj.tests.Inventory_page.Transfer_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;

/** Inventory &gt; Transfer &gt; Store Indent on the new UI: list + Print, Manual indent, Auto indent. CREATES REAL INDENTS. */
public class StoreIndent extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public StoreIndent() { super("Inventory_Transfer_StoreIndent"); }

    public static void main(String[] args) { StoreIndent t = new StoreIndent(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Store Indent", "Inventory > Transfer > Store Indent (/inventory/store-indent)", "&#9888; Creates REAL store indents (one manual, one auto).");
        s.start("Store Indent list", "/inventory/store-indent");
        s.dates("si-from", "si-to", 12);
        int n = 0;
        for (String store : new String[]{InventorySteps.MAIN, InventorySteps.CENTRAL, "Outpatient Pharmacy"}) {
            ui.choose("si-req", 0, store);
            n = s.clickSearch();
            if (n > 0) break;
        }
        s.must("Click Search", "Requesting store, one year of dates, Search", "Indents are listed", n > 0, n + " indent(s); " + s.lastSearch);
        s.selectAndVerify(s.rows(0).first());
        s.report("Click Print and verify the report", "Print");

        s.clickNew("Click Manual indent", "Manual indent", "/inventory/store-indent/new", "The entry form opens");
        s.choose("Requesting store", "se-req", InventorySteps.MAIN);
        s.choose("Issuing store", "se-iss", InventorySteps.CENTRAL);
        s.pickItem("Get items", "");
        s.enter("Indent quantity", "main tbody input[aria-label^='Indent quantity']", System.getProperty("qty", "2"));
        s.enter("Remarks", "#se-rmk", "Automated test remarks");
        s.save("Click Save and verify the success message (manual indent)", "Save", true);

        s.open("/inventory/store-indent");
        s.clickNew("Open Auto Indent", "Auto indent", "/inventory/auto-indent", "The Auto Indent screen opens");
        s.autoIndent();
    }
}
