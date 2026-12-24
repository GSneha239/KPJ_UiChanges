package com.kpj.tests.AncillaryServices_page.KitchenMenu_page;

import com.kpj.tests.ModuleFlow;

/** Ancillary Services &gt; Kitchen &amp; Menu &gt; Kitchen Order Dispatch. The menu entry opens another screen, so only the opening can be checked. */
public class KitchenOrderDispatch extends ModuleFlow {

    public KitchenOrderDispatch() { super("AncillaryServices_KitchenMenu_KitchenOrderDispatch"); }

    public static void main(String[] args) { KitchenOrderDispatch t = new KitchenOrderDispatch(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Ancillary Services - Kitchen & Menu - Kitchen Order Dispatch", "Ancillary Services > Kitchen & Menu > Kitchen Order Dispatch", "Open the screen from the menu.");
        signIn();
        if (!open(new com.kpj.pages.AncillaryServices_page.KitchenMenu_page.KitchenOrderDispatch(page))) return;
        step(page, "Check the dispatch list", "Search and dispatch an order", "The orders are listed", "The screen now opens from the menu. The dispatch steps have to be added to this test.", "MANUAL");
        addSummary("Result", "The screen opens; the dispatch steps are still to be added");
    }
}
