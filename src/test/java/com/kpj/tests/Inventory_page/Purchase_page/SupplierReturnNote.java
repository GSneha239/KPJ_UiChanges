package com.kpj.tests.Inventory_page.Purchase_page;

import com.kpj.core.DevHisBase;

import java.time.LocalDate;

/**
 * Inventory &gt; Purchase &gt; Supplier Return Note (Goods Return Note in the new UI): check the form's types, search a GRN,
 * return one unit, Save, confirm the returnable quantity went down and look for the return in the list.
 * Creates a REAL return note.
 */
public class SupplierReturnNote extends DevHisBase {

    public SupplierReturnNote() { super("Inventory_Purchase_Goods return note"); }

    public static void main(String[] args) {
        SupplierReturnNote t = new SupplierReturnNote();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Goods return note", "Inventory > Purchase > Goods Return Note List",
                "&#9888; Creates a REAL supplier return note: New, Search item, pick a GRN from the last 12 months, "
                        + "return the quantity, Save, then check the list and its Type / Status buttons.");

        String supplier = System.getProperty("srn.supplier", "Vendor 1");
        String storeName = System.getProperty("srn.store", "Pharmacy Main Store");
        String returnQty = System.getProperty("returnQty", "1");
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusMonths(12);
        LocalDate to = today.plusDays(1);           // the server clock can already be on the next day

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        com.kpj.pages.Inventory_page.Purchase_page.SupplierReturnNote srn =
                new com.kpj.pages.Inventory_page.Purchase_page.SupplierReturnNote(page);

        boolean rendered = srn.navigateViaMenu();
        step(page, "Open Supplier Return Note screen", "Click Inventory -> Purchase -> Goods Return Note",
                "The list is shown", rendered ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")",
                rendered ? "PASS" : "FAIL");
        if (!rendered) { addSummary("Result", "FAILED - screen not reached"); return; }

        String printMessage = srn.printFromList();
        step(page, "Print without selecting", "Click Print with no return selected", "A message asks to select a return",
                printMessage.isEmpty() ? "No message appeared" : printMessage,
                printMessage.toLowerCase().contains("select") ? "PASS" : "FAIL");

        boolean form = srn.clickNew();
        step(page, "Click New", "Click New", "The entry form opens", form ? page.url() : "The form did not open",
                form ? "PASS" : "FAIL");
        if (!form) { addSummary("Result", "FAILED - the entry form never opened"); return; }

        srn.click("Consignment");
        boolean consignment = srn.shows("gre-sup") && srn.shows("gre-store");
        step(page, "[Type] Consignment", "Click Consignment", "The consignment return form is shown",
                consignment ? "Supplier, Store and Search item are shown" : "The form is missing", consignment ? "PASS" : "FAIL");
        srn.click("Direct return");
        boolean direct = srn.shows("gp-code") && srn.shows("gp-qty");
        step(page, "[Type] Direct return", "Click Direct return", "Item entry boxes are shown",
                direct ? "Code, Item name, Batch, Quantity boxes are shown" : "No item entry boxes", direct ? "PASS" : "FAIL");
        srn.click("GRN");
        step(page, "[Type] GRN", "Click GRN", "The GRN return form is shown",
                srn.shows("gp-code") ? "The direct return boxes are still shown" : "The GRN form is shown",
                srn.shows("gp-code") ? "FAIL" : "PASS");

        String sup = srn.chooseSupplier(supplier);
        step(page, "Select Supplier", "Select the Supplier", "A supplier is selected", sup.isEmpty() ? "Not selected" : sup,
                sup.isEmpty() ? "FAIL" : "PASS");
        String store = srn.chooseStore(storeName);
        step(page, "Select Store", "Select the Store", "A store is selected", store.isEmpty() ? "Not selected" : store,
                store.isEmpty() ? "FAIL" : "PASS");
        if (sup.isEmpty() || store.isEmpty()) { addSummary("Result", "FAILED - supplier / store"); return; }

        boolean dialog = srn.openSearchItem();
        step(page, "Click Search Item", "Click Search item", "The GRN search dialog opens",
                dialog ? "Dialog opened" : "No dialog", dialog ? "PASS" : "FAIL");
        if (!dialog) { addSummary("Result", "FAILED - the search dialog never opened"); return; }

        String dates = srn.pickSearchDates(from, today);
        step(page, "In dialog box - Search: pick From Date and To Date", "Pick both dates from the calendar",
                "Both dates are entered", dates, dates.contains("not picked") ? "FAIL" : "PASS");

        int found = srn.searchInDialog();
        step(page, "Click Search", "Click Search", "Transaction rows appear", found + " transaction(s)",
                found > 0 ? "PASS" : "FAIL");
        if (found == 0) { addSummary("Result", "FAILED - no GRN to return from"); return; }

        String grn = srn.pickTransaction(15);
        step(page, "In Search Details, tick checkbox for the respective transaction",
                "Tick a GRN that still has quantity to return", "Its items fill the Item list",
                grn.isEmpty() ? "None of the first 15 GRNs has anything left to return" : grn + " - " + srn.lastItem
                        + " (avl for return " + srn.lastAvailable + ")", grn.isEmpty() ? "FAIL" : "PASS");
        if (grn.isEmpty()) { addSummary("Result", "FAILED - nothing left to return"); return; }
        int before = srn.lastAvailable;
        String item = srn.lastItem;

        boolean ticked = srn.tickItem();
        step(page, "In Item List, tick checkbox for the respective item(s)", "Tick the item", "The item is selected",
                ticked ? item : "The box did not stay ticked", ticked ? "PASS" : "FAIL");
        srn.closeDialog("OK");
        int rows = srn.formRows();
        step(page, "Click OK", "Click OK", "The item is added to the form", rows + " line(s) on the form",
                rows > 0 ? "PASS" : "FAIL");
        if (rows == 0) { addSummary("Result", "FAILED - OK added nothing"); return; }

        srn.removeFirstRow();
        int left = srn.formRows();
        step(page, "Remove the line", "Click Remove on the line", "The line leaves the form", left + " line(s) left",
                left == rows - 1 ? "PASS" : "FAIL");

        // add it again, then check Clear
        srn.openSearchItem();
        srn.pickSearchDates(from, today);
        srn.enterGrnNo(grn);
        srn.searchInDialog();
        srn.availableOf(grn);
        srn.tickItem();
        srn.closeDialog("OK");
        srn.clearForm();
        int afterClear = srn.formRows();
        step(page, "Clear", "Add the line again and click Clear", "The form is emptied", afterClear + " line(s) left",
                afterClear == 0 ? "PASS" : "FAIL");

        if (srn.formRows() == 0) {
            srn.chooseSupplier(supplier);
            srn.chooseStore(storeName);
            srn.openSearchItem();
            srn.pickSearchDates(from, today);
            srn.enterGrnNo(grn);
            srn.searchInDialog();
            srn.availableOf(grn);
            srn.tickItem();
            srn.closeDialog("OK");
        }

        String qty = srn.enterReturnQty(returnQty);
        step(page, "For each item, enter Return Qty", "Enter the Return Qty " + returnQty, "The quantity is entered",
                qty, qty.equals(returnQty) ? "PASS" : "FAIL");
        String rate = srn.enterNetRate(System.getProperty("netRate", ""));
        step(page, "Enter net rate", "Enter the Net Rate", "The net rate is entered", rate, rate.isEmpty() ? "FAIL" : "PASS");
        String reason = srn.enterReason("Automation test return");
        step(page, "Enter Reason and Remarks", "Type the reason and remarks", "Both are entered", reason,
                reason.isEmpty() ? "FAIL" : "PASS");

        String toast = srn.save();
        boolean success = com.kpj.pages.Inventory_page.Purchase_page.SupplierReturnNote.isSuccess(toast);
        step(page, "Click Save", "Click Save", "The return is saved",
                srn.lastSaveHttp.isEmpty() ? srn.lastDiagnostics : srn.lastSaveHttp,
                success ? "PASS" : "FAIL");
        step(page, "Verify success toast message", "Read the message shown after Save", "A success message",
                toast.isEmpty() ? "No message appeared - " + srn.lastDiagnostics : toast, success ? "PASS" : "FAIL");
        if (!success) { addSummary("Result", "FAILED - not saved: " + toast); return; }

        // the returnable quantity of the same GRN must have gone down
        srn.navigateViaMenu();
        srn.clickNew();
        srn.chooseSupplier(supplier);
        srn.chooseStore(storeName);
        srn.openSearchItem();
        srn.pickSearchDates(from, today);
        srn.enterGrnNo(grn);
        srn.searchInDialog();
        int after = srn.availableOf(grn);
        step(page, "Verify the returnable quantity went down", "Search the same GRN again",
                "Avl for return is " + (before - Integer.parseInt(returnQty)), "Before " + before + ", now " + after,
                after == before - Integer.parseInt(returnQty) ? "PASS" : "FAIL");
        srn.closeDialog("Close");

        srn.navigateViaMenu();
        srn.pickListDates(today, to);
        boolean listed = false;
        String foundIn = "";
        for (String type : new String[]{"GRN", "Direct return", "Consignment"}) {
            srn.click(type);
            int n = srn.listSearch();
            step(page, "[List] Type " + type, "Click " + type + " and Search", "The list answers",
                    n + " row(s), server answered " + srn.lastSearchStatus, srn.lastSearchStatus == 200 ? "PASS" : "FAIL");
            for (int i = 0; i < n && !listed; i++)
                if (srn.listRow(i).contains(store)) { listed = true; foundIn = type + ": " + srn.listRow(i); srn.selectListRow(i); }
            if (listed) break;
        }
        step(page, "Find the saved return in the list", "Search from " + today + " to " + to + " for each type",
                "The return just saved is listed", listed ? foundIn : "Not listed under GRN, Direct return or Consignment",
                listed ? "PASS" : "FAIL");

        for (String status : new String[]{"Pending", "Approved", "Cancel", "All"}) {
            srn.click(status);
            int n = srn.listSearch();
            step(page, "[List] Status " + status, "Click " + status + " and Search", "The list answers",
                    n + " row(s), server answered " + srn.lastSearchStatus, srn.lastSearchStatus == 200 ? "PASS" : "FAIL");
        }
        boolean export = srn.enabled("Export");
        step(page, "[Button] Export", "Look at Export after the search", "Export is available when rows are listed",
                export ? "Enabled" : "Disabled because the list is empty", export ? "PASS" : "SKIPPED");

        String byStore = srn.filterStore(storeName);
        String bySupplier = srn.filterSupplier(supplier);
        String byNumber = srn.filterGrnNo("PGR");
        int filtered = srn.listSearch();
        String[][] filters = {{"Store", byStore, "storeId="}, {"Supplier", bySupplier, "supplierId="}, {"GRN no.", byNumber, "grnNo=PGR"}};
        for (String[] filter : filters) {
            boolean applied = !filter[1].isEmpty() && srn.lastSearchStatus == 200 && srn.lastSearchUrl.contains(filter[2]);
            step(page, "[Filter] " + filter[0], "Set " + filter[0] + " and click Search", "The search is sent with this filter",
                    filter[1] + "; " + filtered + " row(s), server answered " + srn.lastSearchStatus, applied ? "PASS" : "FAIL");
        }

        boolean opened = srn.clickNew();
        boolean wentBack = opened && srn.back();
        step(page, "[Button] Back", "Click New, then Back", "Returns to the list", page.url(), wentBack ? "PASS" : "FAIL");

        consignmentReturn(srn, supplier, storeName, from, today);
        directReturn(srn, supplier, storeName);

        addSummary("GRN returned from", grn);
        addSummary("Item", item);
        addSummary("Return Qty", returnQty);
        addSummary("Result", toast);
    }

    private void consignmentReturn(com.kpj.pages.Inventory_page.Purchase_page.SupplierReturnNote srn, String supplier, String store,
                                   LocalDate from, LocalDate today) {
        srn.navigateViaMenu();
        srn.clickNew();
        srn.click("Consignment");
        srn.chooseSupplier(supplier);
        srn.chooseStore(store);
        srn.openSearchItem();
        srn.pickSearchDates(from, today);
        int found = srn.searchInDialog();
        String grn = found == 0 ? "" : srn.pickTransaction(15);
        if (grn.isEmpty()) {
            step(page, "[Consignment] Select the consignment GRN", "Search item, pick the dates, Search", "A consignment GRN is listed",
                    found == 0 ? "No consignment GRN for " + supplier : "Nothing is left to return", "SKIPPED");
            srn.closeOpenDialog();
            return;
        }
        int before = srn.lastAvailable;
        srn.tickItem();
        srn.closeDialog("OK");
        step(page, "[Consignment] Select the consignment GRN", "Search item, tick the GRN and its item, OK", "The item is on the form",
                grn + " - " + srn.lastItem, srn.formRows() > 0 ? "PASS" : "FAIL");
        if (srn.formRows() == 0) return;
        srn.enterReturnQty("1");
        srn.enterReason("Automation test return");
        String toast = srn.save();
        boolean saved = com.kpj.pages.Inventory_page.Purchase_page.SupplierReturnNote.isSuccess(toast);
        step(page, "[Consignment] Click Save", "Return Qty 1, reason, Save", "The return is saved",
                toast.isEmpty() ? srn.lastDiagnostics : toast, saved ? "PASS" : "FAIL");
        if (!saved) return;
        srn.navigateViaMenu();
        srn.clickNew();
        srn.click("Consignment");
        srn.chooseSupplier(supplier);
        srn.chooseStore(store);
        srn.openSearchItem();
        srn.pickSearchDates(from, today);
        srn.searchInDialog();
        int after = srn.availableOf(grn);
        step(page, "[Consignment] Verify the returnable quantity went down", "Search the same GRN again",
                "Avl for return is " + (before - 1), "Before " + before + ", now " + after, after == before - 1 ? "PASS" : "FAIL");
        srn.closeOpenDialog();
    }

    private void directReturn(com.kpj.pages.Inventory_page.Purchase_page.SupplierReturnNote srn, String supplier, String store) {
        srn.navigateViaMenu();
        srn.clickNew();
        srn.click("Direct return");
        srn.chooseSupplier(supplier);
        srn.chooseStore(store);
        String code = System.getProperty("srn.directItem", "PH10000000");
        String batch = srn.addFromStock(code, "AUTOB");
        step(page, "[Direct return] Select an item from stock", "Search item, code " + code + ", tick a batch, OK", "The item is on the form",
                batch.isEmpty() ? "No item was added" : batch, batch.isEmpty() ? "FAIL" : "PASS");
        if (batch.isEmpty()) { srn.closeOpenDialog(); return; }
        String available = srn.formCell("Avl qty");
        String qty = srn.enterReturnQty("1");
        String message = srn.toasts();
        step(page, "[Direct return] Enter Return Qty", "Type Return Qty 1", "1 is accepted (Avl qty " + available + ")",
                "Return Qty " + qty + ", Avl for return " + srn.formCell("Avl for return") + (message.isEmpty() ? "" : "; message: " + message),
                qty.equals("1") ? "PASS" : "FAIL");
        srn.enterReason("Automation test return");
        String toast = srn.save();
        step(page, "[Direct return] Click Save", "Click Save", "The return is saved", toast.isEmpty() ? srn.lastDiagnostics : toast,
                com.kpj.pages.Inventory_page.Purchase_page.SupplierReturnNote.isSuccess(toast) ? "PASS" : "FAIL");
    }
}
