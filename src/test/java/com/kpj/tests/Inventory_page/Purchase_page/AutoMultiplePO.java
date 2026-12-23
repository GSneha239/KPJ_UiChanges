package com.kpj.tests.Inventory_page.Purchase_page;

import com.kpj.core.DevHisBase;

import java.util.ArrayList;
import java.util.List;

/**
 * Inventory &gt; Purchase &gt; Auto/ Multiple PO: pick the date and a store, Search, check Select all and Remove, tick one
 * item, let the screen fill its supplier, enter the PO quantity and Generate PO. Creates a REAL purchase order.
 */
public class AutoMultiplePO extends DevHisBase {

    /** The stores tried first, in this order (the user's list). */
    private static final String[] STORE_PRIORITY = {"OPD - Fertility Pharmacy", "Outpatient Pharmacy", "Pharmacy (Central)", "Pharmacy Main Store", "Pharmay Store New"};

    public AutoMultiplePO() { super("Inventory_Purchase_AutoMultiplePO"); }

    public static void main(String[] args) {
        AutoMultiplePO t = new AutoMultiplePO();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Inventory - Purchase - Auto/ Multiple PO", "Inventory > Purchase > Auto PO",
                "&#9888; Creates a REAL purchase order: pick the date and a store, Search, check Select all and Remove, "
                        + "tick one item, check the supplier the screen fills in, enter the PO quantity and Generate PO.");

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        com.kpj.pages.Inventory_page.Purchase_page.AutoMultiplePO apo = new com.kpj.pages.Inventory_page.Purchase_page.AutoMultiplePO(page);

        boolean on = apo.navigateViaMenu();
        step(page, "Open Auto/ Multiple PO screen", "Click Inventory -> Purchase -> Auto PO", "The Auto PO screen is shown",
                on ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED - Auto PO not reached"); return; }

        String date = apo.pickToday();
        boolean dateOk = date.matches("\\d{2}/\\d{2}/\\d{4}");
        step(page, "Pick the date", "Open the Date calendar and pick today", "The date is entered", date, dateOk ? "PASS" : "FAIL");

        // Store, then Search; the next store until the details list rows
        String pinned = System.getProperty("apo.store", STORE_PRIORITY[0]);
        String store = apo.selectStore(pinned);
        step(page, "Select Store", "Open the Store list and click \"" + pinned + "\"", "The store is selected from the list",
                store.isEmpty() ? "FAILED - no store could be selected" : "Store \"" + store + "\" selected", store.isEmpty() ? "FAIL" : "PASS");
        if (store.isEmpty()) { addSummary("Result", "FAILED - no store could be selected"); return; }

        List<String> counts = new ArrayList<>();
        int n = apo.clickSearch();
        counts.add(apo.lastStore + ": " + n);
        for (int i = 1; n == 0 && i < STORE_PRIORITY.length + Integer.getInteger("apo.maxStores", 10); i++) {
            String next = i < STORE_PRIORITY.length ? apo.selectStore(STORE_PRIORITY[i]) : apo.selectStoreAt(i - STORE_PRIORITY.length);
            if (next.isEmpty()) continue;
            n = apo.clickSearch();
            counts.add(next + ": " + n);
        }
        step(page, "Click Search (next store until rows come back)", "Click Search; if the store lists nothing select the next store",
                "Rows are displayed in Auto PO details",
                n > 0 ? n + " row(s) listed for \"" + apo.lastStore + "\" (stores tried: " + counts + ")"
                        : "FAILED - no store listed a row (" + counts + ", last search answered " + apo.lastSearchStatus + ")",
                n > 0 ? "PASS" : "FAIL");
        if (n == 0) { addSummary("Result", "FAILED - no store lists a row in Auto PO details"); return; }

        List<String> heads = apo.headers();
        boolean shown = heads.stream().anyMatch("Supplier"::equalsIgnoreCase) && heads.stream().anyMatch("PO quantity"::equalsIgnoreCase);
        step(page, "Verify Auto PO Details is populated", "Read Auto PO details after Search",
                "The items are listed with their quantities and Supplier column",
                (shown ? "" : "FAILED - ") + n + " row(s); columns " + heads + "; first: " + apo.itemOfRow(0), shown ? "PASS" : "FAIL");

        apo.tickAll(true);
        long all = apo.tickedCount();
        step(page, "Select all items", "Tick the Select all checkbox", "Every row is ticked", all + " of " + n + " ticked",
                all == n ? "PASS" : "FAIL");
        apo.tickAll(false);
        long none = apo.tickedCount();
        step(page, "Clear Select all", "Untick the Select all checkbox", "No row is ticked", none + " still ticked",
                none == 0 ? "PASS" : "FAIL");

        if (n > 1) {
            String removed = apo.itemOfRow(1);
            apo.removeRow(1);
            int left = apo.itemRowCount();
            step(page, "Remove a row", "Click Remove on the second row (" + removed + ")", "The row leaves the list",
                    n + " row(s) before, " + left + " after", left == n - 1 ? "PASS" : "FAIL");
        }

        String item = apo.tickRow(0);
        boolean ticked = apo.tickedCount() == 1;
        step(page, "Select one row in Auto PO Details", "Tick the first row", "One row is selected",
                ticked ? "Ticked: " + item : "FAILED - " + apo.tickedCount() + " rows are ticked", ticked ? "PASS" : "FAIL");
        if (!ticked) { addSummary("Result", "FAILED - no row could be selected"); return; }

        String supplier = apo.supplierOfRow(0, 8);
        step(page, "Verify the Supplier is entered automatically", "After ticking the row read its Supplier cell",
                "The Supplier of the row is filled in by the screen",
                supplier.isEmpty() ? "FAILED - the Supplier stayed empty" : "Supplier \"" + supplier + "\" was filled in",
                supplier.isEmpty() ? "FAIL" : "PASS");

        String wanted = System.getProperty("apo.qty", "10");
        String qty = apo.enterPoQuantity(0, wanted);
        String net = apo.netAmount(0);
        boolean qtyOk = qty.equals(wanted) && !net.replaceAll("[0.,\\s]", "").isEmpty();
        step(page, "Enter the PO quantity", "Type " + wanted + " in PO quantity of the ticked row", "The net amount is worked out",
                "PO quantity " + qty + ", net amount " + net, qtyOk ? "PASS" : "FAIL");

        String toast = apo.generatePO();
        boolean saved = apo.generated(toast);
        String actual = saved ? (toast.isEmpty() ? "Accepted by the server" : toast) + "  [" + apo.lastSaveHttp + "]"
                : "FAILED - " + (toast.isEmpty() ? apo.lastDiagnostics : "the screen answered \"" + toast + "\"  [" + apo.lastSaveHttp + "]");
        step(page, "Click Generate PO & success message", "Click Generate PO; wait for the answer",
                "The purchase order is generated", actual, saved ? "PASS" : "FAIL");

        addSummary("Store", apo.lastStore);
        addSummary("Item", apo.lastItem);
        addSummary("Supplier", apo.lastSupplier.isEmpty() ? "(empty)" : apo.lastSupplier);
        addSummary("Result", actual);
    }
}
