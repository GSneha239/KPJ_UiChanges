package com.kpj.tests.Inventory_page.Purchase_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.Inventory_page.Purchase_page.WorkOrderCompletion;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.PurchaseUi;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Inventory &gt; Purchase &gt; Work Order Completion: saves its own work order, completes it (Store, Supplier, Work order,
 * Invoice no., Invoice date, Save), then finds the completion, opens its line and prints it. Creates REAL records.
 *
 * <pre>
 *   mvn test "-Dtest=com.kpj.tests.Inventory_page.Purchase_page.WorkOrderCompletionTest" "-Ddevhis.postrun=off"
 *   report: test-output/reports/Inventory_Purchase_WorkOrderCompletion.html
 * </pre>
 */
public class WorkOrderCompletionTest extends DevHisBase {

    public WorkOrderCompletionTest() { super("Inventory_Purchase_WorkOrderCompletion"); }

    public static void main(String[] args) {
        WorkOrderCompletionTest t = new WorkOrderCompletionTest();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private void check(String name, String action, String expected, boolean ok, String actual) {
        step(page, name, action, expected, actual, ok ? "PASS" : "FAIL");
    }

    private static boolean asksFor(String message, String word) {
        return message.toLowerCase().contains(word) && !message.toLowerCase().contains("success");
    }

    private static String shown(String message) { return message.isEmpty() ? "No message" : message; }

    @Override
    protected void body() {
        meta("Inventory - Purchase - Work Order Completion", "Inventory > Purchase > Work Order Completion",
                "&#9888; Creates a REAL work order and completes it with a supplier invoice.");

        String storeName = System.getProperty("woc.store", "Pharmacy Main Store");
        String supplierName = System.getProperty("woc.supplier", "Orthomed");
        String code = System.getProperty("woc.code", "PH10000000");
        String item = System.getProperty("woc.item", "Panadol");
        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);     // the server clock can already be on the next day
        String invoiceNo = "9" + String.valueOf(System.currentTimeMillis()).substring(5, 12);   // the app takes digits only

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated", "Logged in", "PASS");

        String order = createWorkOrder(storeName, supplierName, code, item, today, tomorrow);
        check("Create a work order to complete", "Work Order -> New -> " + item + " x 2 @ 5 -> Save",
                "A new work order is listed", !order.isEmpty(), order.isEmpty() ? "No new work order - " + createProblem : order);
        if (order.isEmpty()) { addSummary("Result", "FAILED - there is no work order to complete"); return; }

        WorkOrderCompletion w = new WorkOrderCompletion(page);
        boolean open = w.navigateViaMenu();
        check("Open Work Order Completion", "Click Inventory -> Purchase -> Work Order Completion", "The list opens", open, page.url());
        if (!open) { addSummary("Result", "FAILED - the screen was not reached"); return; }

        String noSelection = w.printExpectingRefusal();
        check("Print without a selection", "Click Print with no completion selected", "A message asks to select a WOC",
                asksFor(noSelection, "select"), shown(noSelection));

        boolean form = w.clickNew();
        check("Click New", "Click New", "The New work order completion form opens", form, page.url());
        if (!form) { addSummary("Result", "FAILED - the form did not open"); return; }

        String noStore = w.saveExpectingRefusal();
        check("Save without a Store", "Click Save on the empty form", "A message asks for the Store", asksFor(noStore, "store"), shown(noStore));
        String store = w.chooseStore(storeName);
        check("Select store", "Select the Store", "A store is selected", !store.isEmpty(), store);
        String noSupplier = w.saveExpectingRefusal();
        check("Save without a Supplier", "Click Save", "A message asks for the Supplier", asksFor(noSupplier, "supplier"), shown(noSupplier));
        String supplier = w.chooseSupplier(supplierName);
        check("Select supplier", "Select the Supplier", "A supplier is selected", !supplier.isEmpty(), supplier);
        String noOrder = w.saveExpectingRefusal();
        check("Save without a Work order", "Click Save", "A message says what is missing and nothing is saved",
                asksFor(noOrder, "please") && !w.onList(), shown(noOrder));

        String picked = w.chooseWorkOrder(order);
        String line = w.lineText();
        check("Select the Work order", "Select " + order, "Its item, quantity 2, price 5 and amount 10 are listed",
                !picked.isEmpty() && line.contains(code) && line.contains(" 2 ") && line.contains(" 5 ") && line.contains(" 10"),
                picked.isEmpty() ? order + " is not offered in the dropdown" : line.isEmpty() ? "No item line" : line);
        if (picked.isEmpty() || line.isEmpty()) { addSummary("Result", "FAILED - the work order could not be selected"); return; }

        w.deleteLine();
        check("Delete the line", "Click Delete on the line", "The line leaves the form", w.lines() == 0, w.lines() + " line(s) left");
        boolean back = w.back();
        check("[Button] Back", "Click Back without saving", "Returns to the list", back, page.url());
        if (!back) w.navigateViaMenu();

        if (!fillForm(w, storeName, supplierName, order)) {
            check("Open the form again", "New -> " + store + ", " + supplier + ", " + order, "The item is listed", false, "No item line");
            addSummary("Result", "FAILED - the form could not be filled again");
            return;
        }
        String invoice = w.enterInvoiceNo(invoiceNo);
        check("Enter Invoice no.", "Type " + invoiceNo, "The number is entered", invoice.equals(invoiceNo), invoice);
        String orderDate = w.pickWorkOrderDate(today);
        check("Pick the Work order date", "Pick today from the calendar", "The date is entered", orderDate.matches("\\d{2}/\\d{2}/\\d{4}"), orderDate);
        String invoiceDate = w.pickInvoiceDate(today);
        check("Pick the Invoice date", "Pick today from the calendar", "The date is entered", invoiceDate.matches("\\d{2}/\\d{2}/\\d{4}"), invoiceDate);
        String remark = w.enterRemark("Automation test");
        check("Enter Remark", "Type a remark", "The remark is entered", remark.equals("Automation test"), remark);

        String toast = w.save();
        check("Click Save & success message", "Click Save", "The completion is saved", PurchaseUi.isSuccess(toast),
                toast.isEmpty() ? "No message - " + w.lastDiagnostics : toast + "  [" + w.lastSaveHttp + "]");
        if (!PurchaseUi.isSuccess(toast)) { addSummary("Result", "FAILED - not saved: " + toast); return; }

        w.navigateViaMenu();
        w.pickDatesLater(today, tomorrow);
        w.search();
        boolean listed = w.inList(invoiceNo);
        String number = listed ? w.numberOf(invoiceNo) : "";
        check("Verify the completion is listed", "Search today's completions", "Invoice " + invoiceNo + " is listed with a WOC no.",
                !number.isEmpty(), listed ? w.rowText(invoiceNo) : "Invoice " + invoiceNo + " is not in the list");
        if (number.isEmpty()) { addSummary("Result", "FAILED - the saved completion is not listed"); return; }

        String details = w.selectRow(number);
        check("Open the completion's line", "Click " + number, "The item is listed below", details.contains(code),
                details.isEmpty() ? "No item line" : details);

        PdfReport.Result pdf = w.print();
        if (pdf.png != null && pdf.png.length > 0)
            step(pdf.png, "Print", "Select the completion and click Print", "The report opens", pdf.diagnostics, pdf.blank ? "FAIL" : "PASS");
        else
            check("Print", "Select the completion and click Print", "The report opens", !pdf.blank, pdf.diagnostics);

        filters(w, number, storeName, supplierName, today, tomorrow);
        invoiceChecks(w, storeName, supplierName, order);

        addSummary("Work order no.", order);
        addSummary("Completion no.", number);
        addSummary("Invoice no.", invoiceNo);
        addSummary("Store / supplier", store + " / " + supplier);
    }

    private boolean fillForm(WorkOrderCompletion w, String store, String supplier, String order) {
        return w.clickNew() && !w.chooseStore(store).isEmpty() && !w.chooseSupplier(supplier).isEmpty()
                && !w.chooseWorkOrder(order).isEmpty() && w.lines() > 0;
    }

    private void filters(WorkOrderCompletion w, String number, String storeName, String supplierName, LocalDate today, LocalDate tomorrow) {
        String otherStore = w.filterOtherStore(storeName);
        w.search();
        check("[Filter] Other store", "Choose another Store and Search", number + " is left out",
                !otherStore.isEmpty() && !w.inList(number), otherStore + ": " + (w.inList(number) ? "still listed" : "left out"));
        String ownStore = w.filterStore(storeName);
        w.search();
        check("[Filter] Store", "Choose the completion's Store and Search", number + " is listed",
                !ownStore.isEmpty() && w.inList(number), ownStore + ": " + (w.inList(number) ? "listed" : "not listed"));

        String otherSupplier = w.filterSupplier("SANCY BERHAD");
        w.search();
        check("[Filter] Other supplier", "Choose another Supplier and Search", number + " is left out",
                !otherSupplier.isEmpty() && !w.inList(number), otherSupplier + ": " + (w.inList(number) ? "still listed" : "left out"));
        String ownSupplier = w.filterSupplier(supplierName);
        w.search();
        check("[Filter] Supplier", "Choose the completion's Supplier and Search", number + " is listed",
                !ownSupplier.isEmpty() && w.inList(number), ownSupplier + ": " + (w.inList(number) ? "listed" : "not listed"));

        w.pickDates(today.minusDays(1), today.minusDays(1));
        w.search();
        boolean yesterday = w.inList(number);
        w.pickDatesLater(today, tomorrow);
        w.search();
        check("[Filter] From date / To date", "Search yesterday, then today", number + " is listed only for today",
                !yesterday && w.inList(number), "Yesterday: " + (yesterday ? "listed" : "left out") + ", today: " + (w.inList(number) ? "listed" : "not listed"));
    }

    /** What the form does with a completed order and with a wrong or missing Invoice no. (only on this test's own order). */
    private void invoiceChecks(WorkOrderCompletion w, String store, String supplier, String order) {
        boolean offered = fillForm(w, store, supplier, order);
        check("A completed order is not offered again", "New -> " + store + ", " + supplier + " -> open Work order",
                order + " is no longer in the dropdown", !offered, offered ? order + " can be completed again" : "Not offered");
        if (!offered) {
            String why = "The completed order is not offered again, and other people's orders are not used";
            step(page, "Letters in Invoice no.", "Type AUTO1 and Save", "A message names the Invoice no.", why, "SKIPPED");
            step(page, "Save without an Invoice no.", "Leave Invoice no. * empty and Save", "A message asks for it", why, "SKIPPED");
            return;
        }
        w.enterInvoiceNo("AUTO1");
        String letters = w.saveExpectingRefusal();
        check("Letters in Invoice no.", "Type AUTO1 and click Save", "It is saved, or a message names the Invoice no.",
                PurchaseUi.isSuccess(letters) || letters.toLowerCase().contains("invoice"), shown(letters));
        if (w.onList() && !fillForm(w, store, supplier, order)) {
            step(page, "Save without an Invoice no.", "Leave Invoice no. * empty and Save", "A message asks for it", "The form could not be filled again", "SKIPPED");
            return;
        }
        w.enterInvoiceNo("");
        String empty = w.saveExpectingRefusal();
        check("Save without an Invoice no.", "Leave Invoice no. * empty and click Save", "A message asks for the Invoice no.",
                asksFor(empty, "invoice") && !w.onList(), shown(empty));
    }

    private String createProblem = "";

    /** Saves a work order of this test's own (2 x 5) and returns its number. */
    private String createWorkOrder(String store, String supplier, String code, String item, LocalDate today, LocalDate tomorrow) {
        com.kpj.pages.Inventory_page.Purchase_page.WorkOrder o = new com.kpj.pages.Inventory_page.Purchase_page.WorkOrder(page);
        if (!o.navigateViaMenu()) { createProblem = "the Work Order list did not open"; return ""; }
        o.search(today, tomorrow, store);
        List<String> before = new ArrayList<>(o.numbers());
        if (!o.clickNew()) { createProblem = "the Work Order form did not open"; return ""; }
        o.chooseStore(store);
        o.chooseSupplier(supplier);
        o.chooseAuthoriser();
        if (o.addLine(code, item, "2") == 0) { createProblem = "the item line was not added"; return ""; }
        o.enter("UOM", "BOX");
        o.enter("Price of", "5");
        o.enter("Remark for", "Automation test");
        o.pickDate(today);
        String toast = o.save();
        if (!com.kpj.pages.Inventory_page.Purchase_page.WorkOrder.isSuccess(toast)) {
            createProblem = toast.isEmpty() ? o.lastDiagnostics : toast;
            return "";
        }
        o.navigateViaMenu();
        o.search(today, tomorrow, store);
        List<String> after = new ArrayList<>(o.numbers());
        after.removeAll(before);
        if (after.isEmpty()) createProblem = "saved, but not in the list";
        return after.isEmpty() ? "" : after.get(0);
    }
}
