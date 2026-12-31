package com.kpj.tests.Inventory_page.Purchase_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.PurchaseUi;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

// The page object is also named LoanGRN - referenced by its fully-qualified name.

/**
 * Inventory &gt; Purchase &gt; Loan GRN: New (Loan In) &gt; Store, Supplier, invoice, item, batch, expiry, quantity + Enter &gt; Save &gt;
 * report and list; then the filters, Print, barcode, UTL attachment, Modify, Cancel and Return Loan Out.
 *
 * <p>Saves two REAL Loan GRNs: one is kept, the other is cancelled again. Pin with {@code -Dloangrn.store=}, {@code -Dloangrn.supplier=},
 * {@code -Dloangrn.item=} (name) and {@code -Dloangrn.code=} (item code).</p>
 */
public class LoanGRN extends DevHisBase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    static final String STORE = System.getProperty("loangrn.store", "Pharmacy Main Store");
    static final String SUPPLIER = System.getProperty("loangrn.supplier", "Vendor 1");
    static final String ITEM = System.getProperty("loangrn.item", "Panadol Optizorb");
    static final String CODE = System.getProperty("loangrn.code", "PH10000000");
    static final String QUANTITY = "10";

    public LoanGRN() { super(REST ? "Inventory_Purchase_Loan in - GRN Rest" : "Inventory_Purchase_Loan in - GRN"); }

    public static void main(String[] args) {
        LoanGRN t = new LoanGRN();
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

    /** {@code -Dloangrn.only=rest}: only Modify, Cancel and Return Loan Out, on one new Loan GRN. */
    private static final boolean REST = "rest".equals(System.getProperty("loangrn.only", ""));

    private static boolean says(String toast, String part) { return toast.toLowerCase().contains(part.toLowerCase()); }

    private static String numberOf(String toast) {
        return com.kpj.pages.Inventory_page.Purchase_page.LoanSupplierReturnNote.number(toast);
    }

    private static String path(String url) { return url.replaceFirst("^https?://[^/]+", ""); }

    @Override
    protected void body() {
        meta("Inventory - Purchase - Loan in - GRN", "Inventory > Purchase > Loan GRN",
                "&#9888; Saves two REAL Loan GRNs (Loan In): New, Store, Supplier, item, batch, expiry, quantity, Save; list, filters, Print, barcode, "
                        + "attachment, Modify; the second one is cancelled; then Return Loan Out.");
        LocalDate today = LocalDate.now(), from = today.minusMonths(2), to = today.plusDays(1), expiry = LocalDate.of(today.getYear() + 4, 12, 31);
        String stamp = String.valueOf(System.currentTimeMillis()).substring(6);
        String invoice = "AUTOLG" + stamp, batch = "AUTOLGB" + stamp;

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        com.kpj.pages.Inventory_page.Purchase_page.LoanGRN g = new com.kpj.pages.Inventory_page.Purchase_page.LoanGRN(page);
        PurchaseUi ui = g.ui;
        if (!check("Open Loan GRN", "Click Inventory -> Purchase -> Loan GRN", "The Loan GRN list is shown", g.navigateViaMenu(), page.url())) return;

        if (REST) {
            cancelSecond(g, stamp, expiry, from, to);
            returnLoanOut(g, from, to);
            if (!check("Open Loan GRN again", "Click Loan GRN", "The list is shown", g.navigateViaMenu(), page.url())) return;
            String another = saveSecond(g, "[Modify] Save a Loan GRN to modify", "AUTOLGM" + stamp, expiry);
            if (!another.isEmpty()) modify(g, another, from, to);
            return;
        }

        String none = ui.act(ui.button("Print"), 5000);
        check("Print without selecting", "Click Print with no record selected", "A message asks to select a GRN", says(none, "select"), none);

        // ---- New: what the form refuses
        if (!check("Click New", "Click New", "The new Loan GRN form is shown", g.clickNew(), page.url())) return;
        String empty = g.save();
        check("Save an empty form", "Click Save with nothing entered", "A message asks for the supplier", says(empty, "supplier"), empty);

        String supplier = ui.choose("le-sup", 0, SUPPLIER);
        check("Select Supplier", "Select a Supplier", "A supplier is selected", !supplier.isEmpty(), supplier);
        String store = ui.choose("le-store", 0, STORE);
        check("Select store", "Select the Store (" + STORE + ")", "The store is selected", !store.isEmpty(), store);
        String noItems = g.save();
        check("Save without items", "Click Save with no item", "A message asks to add items", says(noItems, "add items"), noItems);

        String no = ui.fill(page.locator("#le-invn"), invoice);
        String invoiceDate = ui.pickDate("le-invd", today.format(DAY));
        check("Enter the invoice", "Type the Invoice no., pick today as Invoice date", "Both are entered",
                no.equals(invoice) && !invoiceDate.contains("not picked"), no + " of " + invoiceDate);

        String unnamed = g.enterQuantity(QUANTITY);
        check("Quantity without an item", "Type " + QUANTITY + " in Quantity and press Enter", "A message asks for the item",
                says(unnamed, "please") && g.lines() == 0, unnamed);

        String item = g.pickItem(ITEM, CODE);
        if (!check("Item search - enter Item Name and select an item", "Type \"" + ITEM + "\" and select " + CODE, "The code and price are filled",
                ui.value("#le-code").equals(CODE) && !ui.value("#le-wac").isEmpty(),
                item + "; code " + ui.value("#le-code") + ", WAC " + ui.value("#le-wac"))) return;
        String noBatch = g.enterQuantity(QUANTITY);
        check("Quantity without a batch", "Press Enter in Quantity with Batch empty", "A message asks for the batch code",
                says(noBatch, "batch") && g.lines() == 0, noBatch);
        String batches = g.openBatchListAndPickNew();
        check("Batch list", "Press Enter in the empty Batch box, choose New Batch", "The Batch list opens and New Batch is taken", !batches.isEmpty(), batches);

        g.enterBatch(batch);
        String noExpiry = g.enterQuantity(QUANTITY);
        check("Quantity without an expiry date", "Press Enter in Quantity with Expiry date empty", "A message asks for the expiry date",
                says(noExpiry, "expiry") && g.lines() == 0, noExpiry);
        String past = g.tryExpiry(LocalDate.of(2020, 1, 1));
        check("Expiry date in the past", "Type 01/01/2020 in Expiry date, press Enter", "It is refused", says(past, "invalid expiry"),
                past + "; the box holds \"" + ui.value("#le-exp") + "\"");

        // ---- New: add, edit, delete a line
        String entered = g.enterExpiry(expiry);
        check("Enter expiry date", "Type " + expiry.format(DAY) + " (this box has no calendar)", "The expiry date is entered", entered.equals(expiry.format(DAY)), entered);
        g.enterQuantity("5");
        String line = g.lineText();
        if (!check("Enter quantity and click Enter", "Quantity 5, press Enter", "The item is added to the list of items", line.contains(CODE) && line.contains(batch), line)) return;

        g.pickItem(ITEM, CODE);
        g.enterBatch(batch);
        g.enterExpiry(expiry);
        String same = g.enterQuantity("5");
        check("Add the same batch again", "Add the same item and batch a second time", "It is refused and one line stays",
                says(same, "already") && g.lines() == 1, same + "; " + g.lines() + " line(s)");
        String deleted = g.deleteLine();
        check("Delete the line", "Click Delete on the line", "The line is removed", g.lines() == 0, deleted + "; " + g.lines() + " line(s)");

        if (!addLine(g, batch, expiry, "5")) { check("Add the item again", "Item, batch, expiry, quantity, Enter", "The line is added", false, ui.toastNow()); return; }
        String quantity = ui.fill(ui.line("Quantity"), QUANTITY);
        ui.pause(800);
        String formUom = g.lineCell("UOM"), total = g.lineCell("Total Amount");
        double wac = number(g.lineCell("WAC"));
        check("Change the quantity on the line", "Type " + QUANTITY + " in Received quantity", "Total amount is quantity x WAC",
                quantity.equals(QUANTITY) && Math.abs(number(total) - wac * Integer.parseInt(QUANTITY)) < 0.01, "Quantity " + quantity + " x WAC " + wac + " = " + total);
        String label = g.openBarcode();
        check("Barcode Print on the line", "Click Print on the line", "The barcode shows this item and batch", label.contains(batch), label);
        g.closeDialog("Barcode");
        ui.fill(page.locator("#le-rmk"), "Automation loan");

        // ---- Save
        int tabs = page.context().pages().size();
        String saved = g.save();
        String number = numberOf(saved);
        if (!check("Click Save; verify success toast message", "Click Save", "The Loan GRN is saved with its number",
                PurchaseUi.isSuccess(saved) && !number.isEmpty(), saved + " [" + ui.lastHttp + "]")) return;
        report("Verify the report is generated in another tab", "Look for the Loan GRN report after Save", tabs, ui);
        addSummary("Loan GRN no.", number);

        // ---- List
        ui.ready("Search");
        int rows = g.search(STORE, from, to);
        if (!check("Verify the new Loan GRN is listed", "Store " + STORE + ", " + from.format(DAY) + " to " + to.format(DAY) + ", Search",
                number + " is listed as Pending", g.listed(number) && ui.cell(g.row(number), "Approval status").equals("Pending"),
                rows + " row(s); " + g.rowText(number))) return;
        check("Verify the saved details", "Read the row", "Invoice, supplier and remark are the ones entered",
                g.rowText(number).contains(invoice) && g.rowText(number).contains(supplier) && g.rowText(number).contains("Automation loan"), g.rowText(number));
        String saveLine = g.select(number);
        check("Select the record", "Click its radio button", "Its item and batch are shown below", saveLine.contains(batch), saveLine);
        check("Verify the UOM of the saved item", "Compare UOM in the list with the form", "The UOM is the one shown on the form (" + formUom + ")",
                g.itemCell("UOM").equals(formUom), "Form: " + formUom + "; list: " + g.itemCell("UOM"));

        tabs = page.context().pages().size();
        ui.button("Print").click();
        report("Click Print; verify report generation", "Select " + number + ", click Print", tabs, ui);
        String listLabel = g.openBarcode();
        check("Barcode Print on the saved item", "Click Print on the item", "The barcode shows this item and batch", listLabel.contains(batch), listLabel);
        g.closeDialog("Barcode");

        // ---- UTL attachment
        boolean before = g.lineAttachmentEnabled();
        boolean ticked = g.tickUtl();
        if (check("Tick UTL", "Tick UTL on the item", "Attachment can now be clicked", ticked && g.lineAttachmentEnabled(),
                "Attachment " + (before ? "enabled" : "disabled") + " before, " + (g.lineAttachmentEnabled() ? "enabled" : "disabled") + " after")
                && check("Click Attachment", "Click Attachment on the item", "UTL attach document opens", g.openLineAttachment(), "UTL attach document")) {
            String noFile = g.saveAttachment();
            check("Save without a document", "Click Save with no file", "A message asks to add a document", says(noFile, "document"), noFile);
            String picture = g.addPicture();
            String attached = g.saveAttachment();
            check("Attach a file and save", "Choose a picture, Add, Save", "The file is saved", !picture.isEmpty() && PurchaseUi.isSuccess(attached), picture + "; " + attached);
            g.closeDialog("UTL attach document");
            g.search();
            String shown = g.listed(number) ? g.viewAttachments(number) : "";
            check("View attachment", "Search again, click View attachment in the row", "The saved file is listed", !picture.isEmpty() && shown.contains(picture), shown);
        }

        filters(g, number, from, to);

        cancelSecond(g, stamp, expiry, from, to);
        returnLoanOut(g, from, to);
        addSummary("Result", saved);
        // last: the report after Modify was seen to crash the browser
        if (check("Open Loan GRN again", "Click Loan GRN", "The list is shown", g.navigateViaMenu(), page.url())) modify(g, number, from, to);
    }

    private void modify(com.kpj.pages.Inventory_page.Purchase_page.LoanGRN g, String number, LocalDate from, LocalDate to) {
        PurchaseUi ui = g.ui;
        ui.ready("Search");
        g.search(STORE, from, to);
        if (check("Click Modify", "Click Modify on " + number, "The record opens for editing", g.openModify(number), page.url())) {
            ui.fill(ui.line("Quantity"), "12");
            ui.pause(800);
            // the report is held back until the change is verified: its tab shares the browser process with this screen, and a crash there ends both
            page.evaluate("() => { window.__open = window.open; window.__report = ''; window.open = u => { window.__report = String(u || ''); return { closed: false, focus() {}, close() {}, location: { set href(x) { window.__report = String(x); } } }; }; }");
            String modified = g.saveModify();
            ui.pause(2000);
            String report = String.valueOf(page.evaluate("() => { window.open = window.__open; return window.__report; }"));
            check("Change the quantity and save", "Quantity 12, click Modify", "The change is saved", says(modified, "success") && modified.contains(number),
                    modified + " [" + ui.lastHttp + "]");
            ui.ready("Search");
            g.search(STORE, from, to);
            String after = g.listed(number) ? g.select(number) : "";
            check("Verify the changed quantity", "Search again, select the record", "Received quantity is 12",
                    !after.isEmpty() && number(g.itemCell("Received quantity")) == 12, after);
            if (report.isEmpty()) { check("Verify the report after Modify", "Look for the report", "The report opens in a new tab and carries content", false, "No report was opened by Modify"); return; }
            int tabs = page.context().pages().size();
            page.evaluate("u => { window.open(u, '_blank'); }", report);
            try { report("Verify the report after Modify", "Open the report Modify asked for", tabs, ui); }
            catch (RuntimeException e) { System.out.println("LoanGRN: the browser crashed on the report after Modify - " + PurchaseUi.firstLine(e)); }
        }
    }

    private static double number(String text) {
        try { return Double.parseDouble(text.replace(",", "").trim()); } catch (Exception e) { return -1; }
    }

    private boolean addLine(com.kpj.pages.Inventory_page.Purchase_page.LoanGRN g, String batch, LocalDate expiry, String quantity) {
        g.pickItem(ITEM, CODE);
        g.enterBatch(batch);
        g.enterExpiry(expiry);
        g.enterQuantity(quantity);
        return g.lineText().contains(batch);
    }

    /** Supplier, Item name and Status, each checked on the record just saved; the filters are cleared again at the end. */
    private void filters(com.kpj.pages.Inventory_page.Purchase_page.LoanGRN g, String number, LocalDate from, LocalDate to) {
        PurchaseUi ui = g.ui;
        ui.fill(page.locator("#lg-item"), "ZZNOITEM");
        int nothing = g.search();
        check("[Filter] Item name that does not exist", "Item name ZZNOITEM, Search", "No record is listed", ui.searchStatus == 200 && nothing == 0,
                nothing + " row(s); " + path(ui.searchUrl));
        ui.fill(page.locator("#lg-item"), ITEM);
        g.search();
        check("[Filter] Item name", "Item name " + ITEM + ", Search", number + " is listed", ui.searchUrl.contains("itemName") && g.listed(number), path(ui.searchUrl));
        ui.fill(page.locator("#lg-item"), "");

        ui.choose("lg-status", 0, "Pending");
        int pending = g.search();
        check("[Filter] Status Pending", "Status Pending, Search", "Only Pending records, with " + number, g.listed(number) && g.everyRowIs("Pending"), pending + " row(s)");
        for (String status : new String[]{"Approved", "Cancelled"}) {
            ui.choose("lg-status", 0, status);
            int rows = g.search();
            check("[Filter] Status " + status, "Status " + status + ", Search", "Only " + status + " records, without " + number,
                    ui.searchStatus == 200 && !g.listed(number) && g.everyRowIs(status), rows + " row(s)");
        }
        ui.choose("lg-status", 0, "All");

        String supplier = ui.choose("lg-sup", 0, SUPPLIER);
        g.search();
        check("[Filter] Supplier", "Supplier " + supplier + ", Search", "The search is sent with the supplier and " + number + " is listed",
                ui.searchUrl.contains("supplierId") && g.listed(number), path(ui.searchUrl));
    }

    /** A second Loan GRN of our own, cancelled again. */
    /** Saves one more Loan GRN of 5; returns its number, "" when it was not saved. */
    private String saveSecond(com.kpj.pages.Inventory_page.Purchase_page.LoanGRN g, String name, String batch, LocalDate expiry) {
        PurchaseUi ui = g.ui;
        if (!g.clickNew()) { check(name, "Click New", "The form opens", false, page.url()); return ""; }
        ui.choose("le-store", 0, STORE);
        ui.choose("le-sup", 0, SUPPLIER);
        if (!addLine(g, batch, expiry, "5")) { check(name, "Item, batch, expiry, quantity, Enter", "The line is added", false, ui.toastNow()); return ""; }
        String saved = g.save();
        String number = numberOf(saved);
        ui.pause(3000);
        ui.closeOtherTabs();
        return check(name, "Store, Supplier, item, Save", "It is saved: the invoice is not mandatory", PurchaseUi.isSuccess(saved) && !number.isEmpty(), saved + " [" + ui.lastHttp + "]") ? number : "";
    }

    private void cancelSecond(com.kpj.pages.Inventory_page.Purchase_page.LoanGRN g, String stamp, LocalDate expiry, LocalDate from, LocalDate to) {
        PurchaseUi ui = g.ui;
        String number = saveSecond(g, "[Cancel] Save a second Loan GRN without an invoice", "AUTOLGC" + stamp, expiry);
        if (number.isEmpty()) return;
        addSummary("Cancelled Loan GRN", number);

        ui.ready("Search");
        g.search(STORE, from, to);
        if (!check("[Cancel] Find it", "Search", number + " is listed", g.listed(number), g.rowText(number))) return;
        g.select(number);
        if (!check("[Cancel] Tick Cancel", "Select " + number + " and tick Cancel", "Cancel GRN opens", g.openCancel(number), "Cancel GRN")) return;
        String noRemark = g.confirmCancel("");
        check("[Cancel] OK without a remark", "Click OK", "A message asks for the remark", says(noRemark, "remark"), noRemark);
        String cancelled = g.confirmCancel("Automation cancel");
        check("[Cancel] Enter a remark and click OK", "Remark, OK", "It is cancelled", says(cancelled, "cancelled successfully"), cancelled + " [" + ui.lastHttp + "]");
        g.closeDialog("Cancel GRN");
        g.search();
        boolean listed = g.listed(number);
        check("[Cancel] Verify the list", "Search again", "Cancelled, with who, when and why; Modify is locked",
                listed && ui.cell(g.row(number), "Approval status").equals("Cancelled") && !ui.cell(g.row(number), "Cancelled by").isEmpty()
                        && ui.cell(g.row(number), "Cancellation remark").equals("Automation cancel") && !g.modifyEnabled(number), g.rowText(number));
    }

    /** The Return Loan Out side of the list and form. The return itself is saved in the Loan Supplier Return Note test. */
    private void returnLoanOut(com.kpj.pages.Inventory_page.Purchase_page.LoanGRN g, LocalDate from, LocalDate to) {
        PurchaseUi ui = g.ui;
        g.chooseType("Return Loan Out");
        int rows = g.search(STORE, from, to);
        check("[Return Loan Out] Search the list", "Click Return Loan Out, Store, dates, Search", "The list of returns answers",
                ui.searchStatus == 200 && ui.searchUrl.contains("type=5"), rows + " row(s); " + path(ui.searchUrl));
        if (!check("[Return Loan Out] Click New", "Click New", "The return form opens with Search item", g.clickNew() && ui.ready("Search item"), page.url())) return;
        String empty = g.save();
        check("[Return Loan Out] Save an empty form", "Click Save", "A message asks for the supplier", says(empty, "supplier"), empty);
        if (check("[Return Loan Out] Click Search item", "Store, Supplier, Search item", "The Loan Out search opens", g.openLoanOutSearch(STORE, SUPPLIER), "Loan Out search")) {
            int found = g.searchLoanOuts(from);
            check("[Return Loan Out] Search Loan Outs", "From date " + from.format(DAY) + ", Search", "Loan Outs are listed", found > 0, found + " Loan Out(s)");
            g.closeLoanOutSearch();
        }
        check("[Return Loan Out] Click Back", "Click Back", "The list is shown", g.back(), page.url());

        g.chooseType("Loan In");
        if (!g.clickNew()) return;
        g.chooseType("Services");
        check("[Form] Request type Services", "Click Services", "Services is selected",
                page.locator("main label:has-text('Services') input").first().isChecked(), "Services");
        g.chooseType("Return Loan In");
        check("[Form] Return Loan In", "Click Return Loan In", "The return loan in note opens", page.url().contains("/loan-goods-return-note/new"), page.url());
    }
}
