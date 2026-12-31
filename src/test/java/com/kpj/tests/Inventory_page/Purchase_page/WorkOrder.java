package com.kpj.tests.Inventory_page.Purchase_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Inventory &gt; Purchase &gt; Work Order: New with Store, Supplier, terms, one line (quantity + Enter, price), Save;
 * then find the order in a list of 1 year, open its line, Print, attach a file, cancel that same order and check its items
 * again. Creates a REAL work order; no other order is ever cancelled.
 */
public class WorkOrder extends DevHisBase {

    public WorkOrder() { super("Inventory_Purchase_WorkOrder"); }

    public static void main(String[] args) {
        WorkOrder t = new WorkOrder();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private void check(String name, String action, String expected, boolean ok, String actual) {
        step(page, name, action, expected, actual, ok ? "PASS" : "FAIL");
    }

    /** Compares numbers as numbers, so 2 and 2.00 are the same. */
    private static boolean same(String shown, String entered) {
        try { return new java.math.BigDecimal(shown.replace(",", "")).compareTo(new java.math.BigDecimal(entered)) == 0; }
        catch (NumberFormatException e) { return shown.equalsIgnoreCase(entered); }
    }

    @Override
    protected void body() {
        meta("Inventory - Purchase - Work Order", "Inventory > Purchase > Work Order",
                "&#9888; Creates a REAL work order, attaches a file to it and then cancels it.");

        String storeName = System.getProperty("wo.store", "Pharmacy Main Store");
        String supplierName = System.getProperty("wo.supplier", "Orthomed");
        String code = System.getProperty("wo.code", "PH10000000");
        String item = System.getProperty("wo.item", "Panadol");
        String quantity = "2";
        String price = "5";
        LocalDate today = LocalDate.now();
        LocalDate yearAgo = today.minusYears(1);    // every list is searched with a date range of 1 year
        LocalDate tomorrow = today.plusDays(1);     // the server clock can already be on the next day

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated", "Logged in", "PASS");

        com.kpj.pages.Inventory_page.Purchase_page.WorkOrder w = new com.kpj.pages.Inventory_page.Purchase_page.WorkOrder(page);

        boolean open = w.navigateViaMenu();
        check("Open Work Order", "Click Inventory -> Purchase -> Work Order", "The list opens", open, page.url());
        if (!open) { addSummary("Result", "FAILED - Work Order not reached"); return; }

        w.search(yearAgo, tomorrow, storeName);
        List<String> before = new ArrayList<>(w.numbers());

        boolean form = w.clickNew();
        check("Click New", "Click New", "The Work Order form opens", form, page.url());
        if (!form) { addSummary("Result", "FAILED - the form did not open"); return; }

        String store = w.chooseStore(storeName);
        check("Select store", "Select the Store", "A store is selected", !store.isEmpty(), store);
        String supplier = w.chooseSupplier(supplierName);
        check("Select supplier", "Select the Supplier", "A supplier is selected", !supplier.isEmpty(), supplier);
        if (store.isEmpty() || supplier.isEmpty()) { addSummary("Result", "FAILED - store / supplier"); return; }
        String by = w.chooseAuthoriser();
        check("Select Authorised by", "Select the first person", "A person is selected", !by.isEmpty(), by);

        String noItem = w.saveExpectingRefusal();
        check("Save without an item", "Click Save on the empty form", "A message asks for what is missing",
                !noItem.isEmpty() && !noItem.equalsIgnoreCase("Failed") && !noItem.toLowerCase().contains("success"),
                noItem.isEmpty() ? "No message" : noItem);

        int lines = w.addLine(code, item, quantity);
        check("Enter item code, name, quantity and press Enter", "Type " + code + ", " + item + ", " + quantity + " and press Enter",
                "The line is listed", lines == 1, lines == 1 ? w.lineText() : lines + " line(s)");
        if (lines == 0) { addSummary("Result", "FAILED - the line was not added"); return; }
        w.deleteLine();
        check("Delete the line", "Click Delete on the line", "The line leaves the form", w.lines() == 0, w.lines() + " line(s) left");
        w.addLine(code, item, quantity);

        w.enter("UOM", "BOX");
        String entered = w.enter("Price of", price);
        w.enter("Remark for", "Automation test");
        String net = w.value("wn-n");
        boolean amountOk = net.replaceAll("[^0-9.]", "").startsWith("10");
        check("Enter price", "Type " + price + " in the line's Price", "Net amount = quantity x price (10)", amountOk,
                "Price " + entered + ", total " + w.value("wn-t") + ", net " + net);

        String terms = w.addTerms("Automation test");
        check("Terms and condition", "Open it, pick a payment term and a term, add a remark, Add, Ok", "The term is added",
                !terms.isEmpty(), terms.isEmpty() ? "Nothing was added" : terms);

        String noDate = w.saveExpectingRefusal();
        check("Save without a Date", "Click Save while Date is empty", "A message that names the Date",
                noDate.toLowerCase().contains("date"), noDate.isEmpty() ? "No message" : noDate);
        if (!w.onList()) {
            String date = w.pickDate(today);
            check("Pick the Date", "Pick today from the calendar", "The date is entered", date.matches("\\d{2}/\\d{2}/\\d{4}"), date);
            String toast = w.save();
            boolean saved = w.onList() || com.kpj.pages.Inventory_page.Purchase_page.WorkOrder.isSuccess(toast);
            check("Click Save & success message", "Click Save", "The work order is saved",
                    com.kpj.pages.Inventory_page.Purchase_page.WorkOrder.isSuccess(toast),
                    toast.isEmpty() ? "No message - " + w.lastDiagnostics : toast + "  [" + w.lastSaveHttp + "]");
            if (!saved) { addSummary("Result", "FAILED - not saved: " + toast); return; }
        }

        w.navigateViaMenu();
        w.search(yearAgo, tomorrow, storeName);
        List<String> after = new ArrayList<>(w.numbers());
        after.removeAll(before);
        String number = after.isEmpty() ? "" : after.get(0);
        check("Verify the new work order is listed", "Enter From date and To date (1 year) and click Search", "Records are listed in Work orders, with the new WO number", !number.isEmpty(),
                number.isEmpty() ? "No new work order in the list" : w.numbers().size() + " record(s) listed. New order: " + w.rowText(number));
        if (number.isEmpty()) { addSummary("Result", "FAILED - the saved order is not listed"); return; }

        String listed = w.supplierOf(number);
        check("Supplier name in the list", "Read the Supplier name of the new order", supplier,
                !listed.isEmpty(), listed.isEmpty() ? "The Supplier name is blank" : listed);

        String line = w.selectRow(number);
        check("Open the order's line", "Click the order", "Its item is listed below",
                line.contains(code), line.isEmpty() ? "No item line" : line);

        PdfReport.Result pdf = w.print();
        if (pdf.png != null && pdf.png.length > 0)
            step(pdf.png, "Print", "Select the order and click Print", "The report opens", pdf.diagnostics, pdf.blank ? "FAIL" : "PASS");
        else
            check("Print", "Select the order and click Print", "The report opens", !pdf.blank, pdf.diagnostics);

        String attached = w.attachFile(number);
        check("Attachment", "Attachment -> attach a picture -> Add -> Save", "The document is saved",
                com.kpj.pages.Inventory_page.Purchase_page.WorkOrder.isSuccess(attached), attached.isEmpty() ? "No message" : attached);

        String question = w.selectCancel(number);
        check("Select Cancel WO", "Select Cancel WO on the new order", "A window asks to confirm", !question.isEmpty(),
                question.isEmpty() ? "No window opened" : "The window shows: " + question);
        if (!question.isEmpty()) {
            String cancelled = w.confirmCancel();
            check("Cancel WO - verify success toast message", "Click OK in the window; read the message shown", "A success message appears",
                    com.kpj.pages.Inventory_page.Purchase_page.WorkOrder.isSuccess(cancelled), cancelled.isEmpty() ? "No message appeared" : "Message shown: \"" + cancelled + "\"");

            w.search(yearAgo, tomorrow, storeName);
            boolean marked = w.inList(number) && w.isCancelled(number);
            check("Verify the order is cancelled", "Search 1 year again and look at the order in Work orders", "The order is shown as Cancelled", marked,
                    !w.inList(number) ? number + " is not listed any more" : w.rowText(number) + (marked ? "" : " - it is not shown as Cancelled"));

            if (w.inList(number)) {
                w.selectRow(number);
                List<String> shown = new ArrayList<>(), wrong = new ArrayList<>();
                for (String[] f : new String[][]{{"Item code", code}, {"Item name", item}, {"UOM", "BOX"}, {"WO quantity", quantity}, {"Cost price", price}, {"Net amount", "10"}}) {
                    String value = w.itemValue(f[0]);
                    shown.add(f[0] + " " + value);
                    if (!same(value, f[1])) wrong.add(f[0] + " shows \"" + value + "\" instead of \"" + f[1] + "\"");
                }
                check("Verify the items of the cancelled order", "Click the cancelled order in Work orders and look at Work order items",
                        "The items that were entered are shown", wrong.isEmpty(), wrong.isEmpty() ? "Shown: " + String.join(", ", shown) : String.join("; ", wrong));
            }
        }

        String other = w.filterSupplier("SANCY BERHAD");
        w.search(yearAgo, tomorrow, storeName);
        check("[Filter] Other supplier", "Choose another supplier and Search", number + " is left out",
                !other.isEmpty() && !w.inList(number), other + ": " + (w.inList(number) ? "still listed" : "left out"));
        String own = w.filterSupplier(supplierName);
        w.search(yearAgo, tomorrow, storeName);
        check("[Filter] Supplier", "Choose the order's supplier and Search", number + " is listed",
                !own.isEmpty() && w.inList(number), own + ": " + (w.inList(number) ? "listed" : "not listed"));

        boolean opened = w.clickNew();
        String kept = opened ? w.termsCount() : "";
        check("New form starts empty", "Click New after saving an order", "No terms are carried over",
                opened && kept.isEmpty(), !opened ? "The new form did not open"
                        : kept.isEmpty() ? "No terms" : kept + " term(s) from the previous order are still there");
        boolean wentBack = opened && w.back();
        check("[Button] Back", "Click New, then Back", "Returns to the list", wentBack, page.url());

        addSummary("Work order no.", number);
        addSummary("Store / supplier", store + " / " + supplier);
        addSummary("Item", code + " " + item + " x " + quantity + " @ " + price);
    }
}
