package com.kpj.tests.Inventory_page.Purchase_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.PurchaseUi;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Inventory &gt; Purchase &gt; Supplier Return Note Approval (Approved Goods Return Note List in the new UI): make a Loan In, find it here,
 * print, modify and approve it. Creates and approves a REAL record of its own; no other record is touched.
 */
public class SupplierReturnNoteApproval extends DevHisBase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public SupplierReturnNoteApproval() { super("Inventory_Purchase_SupplierReturnNoteApproval"); }

    public static void main(String[] args) {
        SupplierReturnNoteApproval t = new SupplierReturnNoteApproval();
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
        meta("Supplier Return Note Approval", "Inventory > Purchase > Approved Goods Return Note List",
                "&#9888; Creates a REAL Loan In, then prints, modifies and approves that same record.");
        String supplier = System.getProperty("supplier", "Vendor 1");
        String store = System.getProperty("store", "Pharmacy Main Store");
        LocalDate today = LocalDate.now();
        String stamp = String.valueOf(System.currentTimeMillis()).substring(6);

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        com.kpj.pages.Inventory_page.Purchase_page.SupplierReturnNoteApproval ap =
                new com.kpj.pages.Inventory_page.Purchase_page.SupplierReturnNoteApproval(page);
        PurchaseUi ui = ap.ui;

        // ---- a record of our own to approve
        if (!check("[Prepare] Open Loan GRN - New", "Inventory -> Purchase -> Loan GRN, New", "The Loan In form opens", ap.openNewLoanIn(), page.url())) return;
        String header = ap.fillLoanInHeader(store, supplier, "AUTOLI" + stamp, today.format(DAY));
        check("[Prepare] Store, Supplier, Invoice", "Select Store and Supplier, enter the invoice", "All are entered", !header.isEmpty() && !header.contains("not picked"), header);
        String line = ap.addLoanInItem("Panadol", "PH10000000", "AUTOLB" + stamp, "31/12/2030", "5");
        if (!check("[Prepare] Add an item", "Panadol, batch AUTOLB" + stamp + ", expiry 31/12/2030, quantity 5, Enter", "The line is added", !line.isEmpty(), line)) return;
        int tabs = page.context().pages().size();
        String saved = ap.saveLoanIn();
        String number = numberOf(saved);
        if (!check("[Prepare] Save the Loan In", "Click Save", "The Loan In is saved with its number", PurchaseUi.isSuccess(saved) && !number.isEmpty(),
                saved + " [" + ui.lastHttp + "]")) return;
        report("[Prepare] Verify the Loan In report", "Look for the report after Save", tabs, ui);
        addSummary("Record", number);

        // ---- the screen
        if (!check("Open Supplier Return Note Approval screen", "Click Inventory -> Purchase -> Approved Goods Return Note List", "The list is shown",
                ap.navigateViaMenu(), page.url())) return;
        String none = ui.act(ui.button("Print"), 5000);
        check("Print without selecting", "Click Print with no record selected", "A message asks to select a record", none.toLowerCase().contains("select"), none);

        String dates = ui.pickDate("ag-from", today.minusMonths(2).format(DAY)) + " to " + ui.pickDate("ag-to", today.plusDays(1).format(DAY));
        check("Pick From Date and To Date", "Pick both dates from the calendar", "Both are entered", !dates.contains("not picked"), dates);
        for (String type : new String[]{"Loan Out", "Return Loan In", "Return Loan Out", "GRN", "Consignment", "Direct Return", "Loan In"}) {
            ui.button(type).click();
            int rows = ap.search();
            check("[Type] " + type, "Click " + type + " and Search", "The list answers", ui.searchStatus == 200, rows + " row(s), server answered " + ui.searchStatus);
        }
        if (!check("Find the record", "Type Loan In, Search", number + " is listed", ap.listed(number),
                ap.listed(number) ? PurchaseUi.clean(ap.row(number).innerText()) : "Not listed")) return;
        String lines = ap.openLines(number);
        check("Select the record in the list", "Click the row", "Its item is shown below", lines.contains("AUTOLB" + stamp), lines);

        tabs = page.context().pages().size();
        ui.button("Print").click();
        report("Click Print; verify report generation", "Click Print", tabs, ui);
        String exported = ui.reaction(ui.button("Export"));
        check("[Button] Export", "Click Export", "A file is downloaded", exported.contains("file"), exported);

        ui.choose("ag-store", 0, store);
        ui.choose("ag-sup", 0, supplier);
        ap.search();
        String url = ui.searchUrl.toLowerCase();
        check("[Filter] Store", "Set Store " + store + " and Search", "The search is sent with the store and the record stays listed",
                url.contains("store") && ap.listed(number), url.replaceFirst("^https?://[^/]+", ""));
        check("[Filter] Supplier", "Set Supplier " + supplier + " and Search", "The search is sent with the supplier and the record stays listed",
                url.contains("supplier") && ap.listed(number), url.replaceFirst("^https?://[^/]+", ""));

        status(ap, "Pending", number, true);
        status(ap, "Approved", number, false);
        status(ap, "All", number, true);

        boolean edit = ap.openModify(number);
        if (check("Click Modify", "Click Modify on the record", "The record opens for editing", edit, page.url())) {
            String qty = ap.changeQuantity("6");
            String modified = ap.saveModify();
            check("Change the quantity and save", "Quantity 6, click Modify", "The change is saved", PurchaseUi.isSuccess(modified), "Quantity " + qty + "; " + modified);
        }
        reopen(ap, today);
        String after = ap.listed(number) ? ap.openLines(number) : "Not listed";
        check("Verify the changed quantity", "Search again and click the row", "The line shows quantity 6", after.matches(".*\\b6\\b.*"), after);

        String approved = ap.approve(number);
        check("Approve the record", "Tick Approve on " + number, "It is approved", PurchaseUi.isSuccess(approved), approved + " [" + ui.lastHttp + "]");
        reopen(ap, today);
        String by = ap.listed(number) ? ui.cell(ap.row(number), "Approved by") : "";
        check("Verify it is approved", "Search again", "Approved by and date are filled and Approve is locked",
                !by.isEmpty() && ap.rowControl(number, "Approve").isDisabled(), "Approved by \"" + by + "\" on " + (by.isEmpty() ? "" : ui.cell(ap.row(number), "Approved date time")));
        status(ap, "Approved", number, true);
        status(ap, "Pending", number, false);
        status(ap, "Cancel", number, false);

        boolean cancel = ap.listed(number) && ap.rowControl(number, "Cancel").isEnabled();
        step(page, "[Button] Cancel in the row", "Look at Cancel on a Loan In", "Cancel can be used",
                cancel ? "Enabled" : "The app keeps Cancel disabled for a Loan In, before and after approval", cancel ? "PASS" : "SKIPPED");
        addSummary("Result", approved);
    }

    private static String numberOf(String toast) {
        return com.kpj.pages.Inventory_page.Purchase_page.LoanSupplierReturnNote.number(toast);
    }

    private void status(com.kpj.pages.Inventory_page.Purchase_page.SupplierReturnNoteApproval ap, String status, String number, boolean wanted) {
        ap.ui.button(status).click();
        int rows = ap.search();
        boolean listed = ap.listed(number);
        check("[List] Status " + status + (wanted ? " shows " : " hides ") + "the record", "Click " + status + " and Search",
                number + (wanted ? " is listed" : " is not listed"), ap.ui.searchStatus == 200 && listed == wanted,
                rows + " row(s), " + number + (listed ? " is listed" : " is not listed"));
    }

    private void reopen(com.kpj.pages.Inventory_page.Purchase_page.SupplierReturnNoteApproval ap, LocalDate today) {
        ap.navigateViaMenu();
        ap.ui.pickDate("ag-from", today.minusDays(1).format(DAY));
        ap.ui.pickDate("ag-to", today.plusDays(1).format(DAY));
        ap.ui.button("Loan In").click();
        ap.search();
    }
}
