package com.kpj.tests.Inventory_page.Purchase_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.PurchaseUi;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Inventory &gt; Purchase &gt; Loan Supplier Return Note (Loan Goods Return Note in the new UI): save a Loan Out from stock, find it in
 * the list, then take it back with Return Loan Out. Creates REAL records.
 */
public class LoanSupplierReturnNote extends DevHisBase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public LoanSupplierReturnNote() { super("Inventory_Purchase_LoanSupplierReturnNote"); }

    public static void main(String[] args) {
        LoanSupplierReturnNote t = new LoanSupplierReturnNote();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private boolean check(String name, String action, String expected, boolean ok, String actual) {
        step(page, name, action, expected, actual == null || actual.isEmpty() ? "Nothing was shown" : actual, ok ? "PASS" : "FAIL");
        return ok;
    }

    /** Judges the report tab opened by the last click and closes it. */
    private void report(String name, String action, int tabsBefore, PurchaseUi ui) {
        PdfReport.Result r = PdfReport.capture(page, tabsBefore, 20000);
        String expected = "The report opens in a new tab and carries content";
        if (r.png != null && r.png.length > 0) step(r.png, name, action, expected, r.diagnostics, r.blank ? "FAIL" : "PASS");
        else step(page, name, action, expected, r.diagnostics, r.blank ? "FAIL" : "PASS");
        ui.closeOtherTabs();
    }

    @Override
    protected void body() {
        meta("Loan Supplier Return Note", "Inventory > Purchase > Loan Goods Return Note",
                "&#9888; Creates a REAL Loan Out: New, Supplier, Store, item from stock, Return Qty, Save; then the list and Return Loan Out.");
        String supplier = System.getProperty("supplier", "Vendor 1");
        String store = System.getProperty("store", "Pharmacy Main Store");
        String code = System.getProperty("item", "PH10000000");
        LocalDate today = LocalDate.now();

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        com.kpj.pages.Inventory_page.Purchase_page.LoanSupplierReturnNote loan =
                new com.kpj.pages.Inventory_page.Purchase_page.LoanSupplierReturnNote(page);
        PurchaseUi ui = loan.ui;
        if (!check("Open Loan Supplier Return Note screen", "Click Inventory -> Purchase -> Loan Goods Return Note", "The list is shown",
                loan.navigateViaMenu(), page.url())) return;

        String none = ui.act(ui.button("Print"), 5000);
        check("Print without selecting", "Click Print with no record selected", "A message asks to select a record",
                none.toLowerCase().contains("select"), none);

        if (!check("Click New", "Click New", "The Loan Out form opens", loan.clickNew(), page.url())) return;
        String empty = loan.save();
        check("Save an empty form", "Click Save with nothing entered", "A message names what is missing",
                !empty.isEmpty() && !PurchaseUi.isSuccess(empty), empty);

        String sup = loan.chooseSupplier(supplier);
        check("Select Supplier", "Select the Supplier", "A supplier is selected", !sup.isEmpty(), sup);
        String st = loan.chooseStore(store);
        check("Select Store", "Select the Store", "A store is selected", !st.isEmpty(), st);

        String batch = loan.addFromStock(code, "AUTOB");
        if (!check("Search Item: pick an item from stock", "Search item, code " + code + ", Search, tick a batch, OK", "The item is on the form",
                !batch.isEmpty(), batch)) return;

        loan.removeLine();
        check("Delete the line", "Click Delete on the line", "The line leaves the form", loan.formRows() == 0, loan.formRows() + " line(s) left");
        if (loan.formRows() == 0) loan.addFromStock(code, "AUTOB");
        loan.clearForm();
        check("Clear", "Add the line again and click Clear", "The form is emptied", loan.formRows() == 0, loan.formRows() + " line(s) left");
        if (loan.formRows() == 0) {
            loan.chooseSupplier(supplier);
            loan.chooseStore(store);
            loan.addFromStock(code, "AUTOB");
        }

        String noQty = loan.save();
        check("Save without Return Qty", "Click Save with the Return Qty empty", "A message asks for a quantity",
                noQty.toLowerCase().contains("quantity"), noQty);
        String over = loan.enterReturnQty("999999");
        String overMessage = ui.toastNow();
        check("Return Qty above the stock", "Type Return Qty 999999", "It is refused",
                overMessage.toLowerCase().contains("less than") || !over.equals("999999"), "Box shows " + over + "; " + overMessage);
        String available = loan.formCell("Avl for return");
        String qty = loan.enterReturnQty("1");
        check("Enter Return Qty", "Type Return Qty 1", "1 is accepted", qty.equals("1"), "Return Qty " + qty + ", available " + available);
        String remark = loan.enterReason("Automation loan out");
        check("Enter Reason and Remarks", "Type the reason and remarks", "Both are entered", remark.equals("Automation loan out"), remark);

        int tabs = page.context().pages().size();
        String toast = loan.save();
        String number = com.kpj.pages.Inventory_page.Purchase_page.LoanSupplierReturnNote.number(toast);
        if (!check("Click Save; verify success toast", "Click Save", "The Loan Out is saved with its number",
                PurchaseUi.isSuccess(toast) && !number.isEmpty(), toast + " [" + ui.lastHttp + "]")) return;
        report("Verify report generation", "Look for the report after Save", tabs, ui);
        addSummary("Loan Out", number + ", " + batch);

        // ---- list
        loan.navigateViaMenu();
        ui.pickDate("lr-from", today.minusMonths(2).format(DAY));
        ui.pickDate("lr-to", today.plusDays(1).format(DAY));
        int n = ui.searchList(com.kpj.pages.Inventory_page.Purchase_page.LoanSupplierReturnNote.LIST_API);
        boolean listed = loan.listed(number);
        check("Find the saved Loan Out in the list", "Type Loan Out, last 2 months, click Search", number + " is listed", listed,
                listed ? PurchaseUi.clean(loan.row(number).innerText()) : "Not listed (" + n + " row(s), server answered " + ui.searchStatus + ")");
        for (String status : new String[]{"Pending", "Approve", "Cancel", "All"}) {
            ui.button(status).click();
            int rows = ui.searchList(com.kpj.pages.Inventory_page.Purchase_page.LoanSupplierReturnNote.LIST_API);
            check("[List] Status " + status, "Click " + status + " and Search", "The list answers", ui.searchStatus == 200,
                    rows + " row(s), server answered " + ui.searchStatus);
        }
        String plain = ui.searchUrl;
        String[][] filters = {{"Store", ui.choose("lr-store", 0, store)}, {"Supplier", ui.choose("lr-sup", 0, supplier)}, {"Item name", ui.fill(page.locator("#lr-item"), "Panadol")}};
        ui.searchList(com.kpj.pages.Inventory_page.Purchase_page.LoanSupplierReturnNote.LIST_API);
        String[] parameters = {"store", "supplier", "item"};
        for (int i = 0; i < filters.length; i++) {
            String added = ui.searchUrl.toLowerCase();
            check("[Filter] " + filters[i][0], "Set " + filters[i][0] + " and click Search", "The search is sent with this filter",
                    !added.equalsIgnoreCase(plain) && added.contains(parameters[i]), filters[i][1] + "; " + ui.searchUrl.replaceFirst("^https?://[^/]+", ""));
        }

        // ---- take it back
        loan.navigateViaMenu();
        loan.clickNew();
        if (!check("[Return Loan Out] Open the form", "New, click Return Loan Out", "The return form opens", loan.openReturnLoanOut(), page.url())) return;
        if (!check("[Return Loan Out] Click Search item", "Select Store and Supplier, click Search item", "The Loan Out search opens",
                loan.openLoanOutSearch(supplier, store), "Loan Out search")) return;
        int found = loan.searchLoanOut();
        String first = loan.tickLoanOut(number);
        check("[Return Loan Out] Find the saved Loan Out", "Click Search", number + " is offered", !first.equals("(not found)"), found + " Loan Out(s) listed");
        if (first.equals("(not found)")) { loan.closeLoanOutSearch(); return; }
        if (!check("[Return Loan Out] Tick it to list its items", "Tick " + number, "Its item is listed", !first.isEmpty(),
                first.isEmpty() ? "No item is listed for " + number : first)) { loan.closeLoanOutSearch(); return; }
        int back = loan.acceptLoanOut();
        check("[Return Loan Out] Click OK", "Tick the item, click OK", "The item is on the form", back > 0, back + " line(s)");
        String returned = loan.save();
        check("[Return Loan Out] Click Save", "Click Save", "The return is saved", PurchaseUi.isSuccess(returned), returned + " [" + ui.lastHttp + "]");
    }
}
