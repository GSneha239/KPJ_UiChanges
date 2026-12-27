package com.kpj.tests.Inventory_page.Transfer_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;

/** Inventory &gt; Transfer &gt; Receive Issue Item on the new UI (/inventory/receive-issue). RECEIVES A REAL TRANSFER. */
public class ReceiveIssueItemFlow extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public ReceiveIssueItemFlow() { super("Inventory_Transfer_ReceiveIssueItemFlow"); }

    public static void main(String[] args) { ReceiveIssueItemFlow t = new ReceiveIssueItemFlow(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Transfer - Receive Issue Item", "Inventory > Transfer > Receive Issue Item (/inventory/receive-issue)", "&#9888; Receives a real pending transfer.");
        s.listThenReceive("Receive Issue Item", "/inventory/receive-issue", "ri", "rn");
    }
}
