package com.kpj.tests.Inventory_page.Transfer_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;

/** Inventory &gt; Transfer &gt; Auto Indent on the new UI (/inventory/auto-indent). SAVES ONE REAL AUTO INDENT. */
public class AutoIndent extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public AutoIndent() { super("Inventory_Transfer_AutoIndent"); }

    public static void main(String[] args) { AutoIndent t = new AutoIndent(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Transfer - Auto Indent", "Inventory > Transfer > Auto Indent (/inventory/auto-indent)", "&#9888; Saves one REAL auto indent.");
        s.start("Auto Indent", "/inventory/auto-indent");
        s.autoIndent();
    }
}
