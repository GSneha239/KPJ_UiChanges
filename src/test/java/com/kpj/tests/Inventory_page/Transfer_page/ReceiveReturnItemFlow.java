package com.kpj.tests.Inventory_page.Transfer_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;

/** Inventory &gt; Transfer &gt; Receive Return Item on the new UI (/inventory/receive-return). RECEIVES A REAL RETURN. */
public class ReceiveReturnItemFlow extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public ReceiveReturnItemFlow() { super("Inventory_Transfer_ReceiveReturnItem"); }

    public static void main(String[] args) { ReceiveReturnItemFlow t = new ReceiveReturnItemFlow(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Receive Return Item", "Inventory > Transfer > Receive Return Item (/inventory/receive-return)", "&#9888; Receives a real pending return.");
        s.listThenReceive("Receive Return Item", "/inventory/receive-return", "rrl", "rrn");
    }
}
