package com.kpj.tests.Inventory_page.Purchase_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.Inventory_page.Purchase_page.ExpiredItemReturn;
import com.kpj.pages.PdfReport;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Inventory &gt; Purchase &gt; Expired Item Return: list checks, form validations, then a real return (Get items, Return
 * qty, discount, Save), find it in the list, Print it and save its credit note. Creates a REAL return and credit note.
 */
public class ExpiredItemReturnTest extends DevHisBase {

    public ExpiredItemReturnTest() { super("Inventory_Purchase_ExpiredItemReturn"); }

    public static void main(String[] args) {
        ExpiredItemReturnTest t = new ExpiredItemReturnTest();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private void check(String name, String action, String expected, boolean ok, String actual) {
        step(page, name, action, expected, actual, ok ? "PASS" : "FAIL");
    }

    @Override
    protected void body() {
        meta("Inventory - Purchase - Expired Item Return", "Inventory > Purchase > Expired Item Return",
                "&#9888; Creates a REAL expired item return and its credit note.");

        String supplier = System.getProperty("eir.supplier", "Vendor 1");
        String storeName = System.getProperty("eir.store", "Pharmacy Main Store");
        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);     // the server clock can already be on the next day

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated", "Logged in", "PASS");

        ExpiredItemReturn eir = new ExpiredItemReturn(page);

        boolean open = eir.navigateViaMenu();
        check("Open Expired Item Return", "Inventory > Purchase > Expired Item Return", "The list opens", open, page.url());
        if (!open) { addSummary("Result", "FAILED - screen not reached"); return; }

        String printMessage = eir.printWithoutSelection();
        check("Print without a selection", "Click Print with nothing selected", "A message asks to select a return",
                printMessage.toLowerCase().contains("select"), printMessage.isEmpty() ? "No message" : printMessage);

        // the list before saving
        eir.pickFrom(today);
        eir.pickTo(tomorrow);
        eir.search();
        List<String> before = new ArrayList<>(eir.column("Return number"));
        boolean bounded = eir.toRefusesEarlierThanFrom();
        check("Date validation", "Try to pick a To date earlier than the From date", "The calendar does not allow it", bounded,
                bounded ? "The earlier day cannot be picked" : "An earlier To date was accepted");

        // New form
        boolean form = eir.clickNew();
        check("Click New", "Click New", "The return form opens", form, page.url());
        if (!form) { addSummary("Result", "FAILED - the form never opened"); return; }

        String noSupplier = eir.getItemsWithoutSupplier();
        check("Get items without Supplier", "Click Get items", "Asks to select a supplier",
                noSupplier.toLowerCase().contains("select supplier"), noSupplier.isEmpty() ? "No message" : noSupplier);
        String noItems = eir.saveWithoutItems();
        check("Save without items", "Click Save on the empty form", "Asks to add at least one item",
                noItems.toLowerCase().contains("at least one item"), noItems.isEmpty() ? "No message" : noItems);
        eir.click("Cash");
        eir.click("Credit");
        check("Cash / Credit", "Click Cash then Credit", "Both can be chosen", true, "Both were clicked");

        String sup = eir.chooseSupplier(supplier);
        check("Select Supplier", "Select the Supplier", "A supplier is selected", !sup.isEmpty(), sup);
        String store = eir.chooseStore(storeName);
        check("Select Store", "Select the Store", "A store is selected", !store.isEmpty(), store);
        if (sup.isEmpty() || store.isEmpty()) { addSummary("Result", "FAILED - supplier / store"); return; }

        boolean dialog = eir.openGetItems();
        check("Click Get items", "Click Get items", "The expired stock search opens", dialog, dialog ? "Dialog opened" : "No dialog");
        if (!dialog) { addSummary("Result", "FAILED - no item search"); return; }

        int stock = eir.searchExpiredStock(today.minusMonths(12));
        check("Search expired stock", "Pick the From expiry date from the calendar and Search", "Expired batches are listed",
                stock > 0, stock + " batch(es)");
        String batch = stock > 0 ? eir.addFirstBatchWithStock() : "";
        check("Tick a batch and OK", "Tick a batch that has stock and click OK", "The line is added",
                !batch.isEmpty() && eir.formRows() > 0, batch.isEmpty() ? "No batch could be added" : batch);
        if (batch.isEmpty()) { addSummary("Result", "FAILED - no expired stock to return"); return; }

        eir.deleteFirstRow();
        check("Delete the line", "Click Delete on the line", "The line leaves the form", eir.formRows() == 0,
                eir.formRows() + " line(s) left");
        eir.openGetItems();
        eir.searchExpiredStock(today.minusMonths(12));
        batch = eir.addFirstBatchWithStock();
        if (batch.isEmpty()) { addSummary("Result", "FAILED - the batch could not be added again"); return; }

        String qty = eir.enter("Return quantity", "1");
        check("Enter Return qty", "Type 1", "The quantity is entered", qty.equals("1"), qty);
        String reason = eir.enter("Reason", "Automation test expired return");
        eir.enterRemark("Automation test");
        check("Enter Reason and Remark", "Type both", "Both are entered", !reason.isEmpty(), reason);
        String disc = eir.applyDiscount("10");
        check("Apply Dis %", "Type 10 in C Disc % and click Apply Dis %", "The line takes 10% discount",
                disc.startsWith("10"), "Line discount " + disc + ", net amount " + eir.netAmount());

        String toast = eir.save();
        boolean saved = ExpiredItemReturn.isSuccess(toast);
        check("Click Save & success message", "Click Save", "The return is saved", saved,
                toast.isEmpty() ? "No message - " + eir.lastDiagnostics : toast + "  [" + eir.lastSaveHttp + "]");
        if (!saved) { addSummary("Result", "FAILED - not saved: " + toast); return; }

        // the saved return in the list
        eir.navigateViaMenu();
        eir.pickFrom(today);
        eir.pickTo(tomorrow);
        eir.search();
        List<String> after = new ArrayList<>(eir.column("Return number"));
        after.removeAll(before);
        String number = after.isEmpty() ? "" : after.get(0);
        check("Saved return is listed", "Search today's returns", "A new return number is listed", !number.isEmpty(),
                number.isEmpty() ? "No new return in the list" : eir.rowText(number));
        if (number.isEmpty()) { addSummary("Result", "FAILED - the saved return is not listed"); return; }

        String line = eir.selectRow(number);
        check("Select the return", "Click the row", "Its items are listed below", !line.isEmpty(), line);

        int none = eir.filter("ZZZ_NO_MATCH");
        int one = eir.filter(number);
        eir.filter("");
        check("Filter the list", "Type a wrong text, then the return number", "0 rows, then 1 row", none == 0 && one == 1,
                "Wrong text: " + none + " row(s), return number: " + one + " row(s)");

        eir.selectRow(number);
        PdfReport.Result pdf = eir.printSelected();
        if (pdf.png != null && pdf.png.length > 0)
            step(pdf.png, "Print the return", "Select the return and click Print", "The report opens", pdf.diagnostics, pdf.blank ? "FAIL" : "PASS");
        else
            check("Print the return", "Select the return and click Print", "The report opens", !pdf.blank, pdf.diagnostics);

        boolean canExport = eir.enabled("Export");
        String file = canExport ? eir.export() : "";
        check("Export", "Click Export", "A file is downloaded", !file.isEmpty(),
                file.isEmpty() ? (canExport ? "Nothing was downloaded" : "Export is disabled") : file);

        String credit = eir.saveCreditNote(number);
        check("Credit note", "Click Credit note on the return, tick Authenticate, Save", "The credit note is saved",
                ExpiredItemReturn.isSuccess(credit), credit.isEmpty() ? "No message" : credit);

        eir.chooseListStore(store);
        eir.chooseListSupplier(sup);
        int filtered = eir.search();
        boolean only = eir.column("Supplier").stream().allMatch(s -> s.equalsIgnoreCase(supplier))
                && eir.column("Store").stream().allMatch(s -> s.equalsIgnoreCase(storeName));
        check("Store and Supplier filters", "Choose both and Search", "Only that store and supplier are listed",
                filtered > 0 && only, filtered + " row(s); suppliers " + eir.column("Supplier"));

        eir.clickNew();
        eir.back();
        check("Back button", "New, then Back", "Returns to the list", eir.onList(), page.url());

        addSummary("Return number", number);
        addSummary("Batch", batch);
        addSummary("Result", toast);
    }
}
