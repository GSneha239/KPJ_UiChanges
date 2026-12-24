package com.kpj.tests.Inventory_page.Purchase_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;

import java.time.LocalDate;

/**
 * Inventory &gt; Purchase &gt; GRN: New with store, supplier, invoice, PR type and one item (quantity, batch, expiry,
 * FOC), Save, check the report, then find it in the list, open it and Approve it. Creates a REAL GRN and approves it.
 */
public class GRN extends DevHisBase {

    static final String STORE = System.getProperty("grn.store", "Pharmacy Main Store");
    static final String PR_TYPE = System.getProperty("grn.prtype", "Non-Inventory");
    static final String ITEM = System.getProperty("grn.item", "Panadol");
    static final String SERVICE_ITEM = System.getProperty("grn.serviceItem", "MAINTENANCE");
    static final String CONSIGNMENT_ITEM = System.getProperty("grn.consignmentItem", "Advanix");
    static final String SUPPLIER = System.getProperty("grn.supplier", "Orthomed");
    static final String QUANTITY = "10";
    static final String FOC = "1";

    /** -Dgrn.only=consignment runs just the consignment part, with a report of its own. */
    static final boolean CONSIGNMENT_ONLY = "consignment".equalsIgnoreCase(System.getProperty("grn.only", ""));

    public GRN() { super(CONSIGNMENT_ONLY ? "Inventory_Purchase_GRN_Consignment" : "Inventory_Purchase_GRN"); }

    public static void main(String[] args) {
        GRN t = new GRN();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private void check(String name, String action, String expected, boolean ok, String actual) {
        step(page, name, action, expected, actual, ok ? "PASS" : "FAIL");
    }

    private void report(PdfReport.Result pdf, String name, String action) {
        if (pdf.png != null && pdf.png.length > 0)
            step(pdf.png, name, action, "The report opens", pdf.diagnostics, pdf.blank ? "FAIL" : "PASS");
        else
            check(name, action, "The report opens", !pdf.blank, pdf.diagnostics);
    }

    @Override
    protected void body() {
        meta("Inventory - Purchase - GRN", "Inventory > Purchase > GRN",
                "&#9888; Saves a REAL GRN and approves it. The Expiry date box has no calendar, so the date is typed there.");

        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);     // the server clock can already be on the next day

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.Inventory_page.Purchase_page.GRN g = new com.kpj.pages.Inventory_page.Purchase_page.GRN(page);

        boolean list = g.navigateViaMenu();
        check("Open GRN", "Click Inventory -> Purchase -> GRN", "The GRN list is shown", list, page.url());
        if (!list) { addSummary("Result", "FAILED - GRN not reached"); return; }
        if (CONSIGNMENT_ONLY) { convertConsignment(g, today, tomorrow); return; }

        boolean form = g.clickNew();
        check("Click New", "Click New", "The new GRN form is shown", form, page.url());
        if (!form) { addSummary("Result", "FAILED - the GRN form did not open"); return; }

        String supplier = g.chooseSupplier(SUPPLIER);
        check("Select Supplier", "Select a Supplier", "A supplier is selected", !supplier.isEmpty(), supplier);
        String store = g.chooseStore(STORE);
        check("Select store", "Select the Store (" + STORE + ")", "The store is selected", !store.isEmpty(), store);
        if (supplier.isEmpty() || store.isEmpty()) { addSummary("Result", "FAILED - supplier / store"); return; }

        String invoice = "AUTOINV" + String.valueOf(System.currentTimeMillis()).substring(6);
        String typed = g.enterInvoiceNo(invoice);
        check("Enter invoice no", "Enter the Invoice No.", "The number is entered", typed.equals(invoice), typed);
        String invoiceDate = g.pickInvoiceDate(today);
        check("Pick invoice date", "Pick today from the calendar", "The date is entered",
                invoiceDate.matches("\\d{2}/\\d{2}/\\d{4}"), invoiceDate);
        String pr = g.choosePrType(PR_TYPE);
        check("Select PR Type", "Select the PR Type (" + PR_TYPE + ")", "The PR type is selected", !pr.isEmpty(), pr);

        g.click("Services");
        check("[Request type] Services", "Click Services", "The form stays usable", g.shows("ge-sup"), "Services chosen");
        g.click("Material");
        g.click("Purchase order");
        boolean hidden = !g.shows("ge-name");
        check("[Type] Purchase order", "Click Purchase order", "Item search is replaced by PO Listing", hidden,
                hidden ? "Item search is hidden" : "Item search is still shown");
        String po = g.openDialog("PO Listing");
        check("PO Listing", "Click PO Listing", "The purchase order search opens", po.contains("Purchase orders"),
                po.isEmpty() ? "No dialog" : "Dialog opened");
        if (!po.isEmpty()) {
            g.pressInDialog("Search");
            String result = g.dialogText();
            check("PO Listing - Search", "Click Search", "The search answers", result.contains("Purchase orders"),
                    result.substring(0, Math.min(200, result.length())));
            g.pressInDialog("Cancel");
        }
        g.click("Direct purchase");
        String credit = g.openDialog("Credit note");
        check("Credit note", "Click Credit note", "The credit note list opens", credit.toLowerCase().contains("credit"),
                credit.isEmpty() ? "No dialog" : "Dialog opened");
        if (credit.contains("No credit notes"))
            step(page, "Credit note - apply", "Look at the list", "A credit note can be ticked",
                    "There is no credit note for " + supplier, "SKIPPED");
        if (!credit.isEmpty()) g.pressInDialog("Close");

        // the Type buttons can reset the header, so make sure it is still filled
        g.chooseSupplier(SUPPLIER);
        g.chooseStore(STORE);
        g.choosePrType(PR_TYPE);
        g.enterInvoiceNo(invoice);
        g.pickInvoiceDate(today);

        String picked = g.searchAndPickItem(ITEM);
        check("Item search - enter Item Name and select it", "Type \"" + ITEM + "\" and select the item",
                "The item code is filled", !picked.isEmpty() && !g.itemCode().isEmpty(), picked + " (" + g.itemCode() + ")");
        if (picked.isEmpty()) { addSummary("Result", "FAILED - no item found"); return; }

        String focus = g.enterQuantityAndEnter(QUANTITY);
        check("Enter quantity and press Enter", "Type " + QUANTITY + " and press Enter", "The cursor moves to FOC",
                focus.equals("ge-foc"), "Cursor is in " + focus);
        String batch = "AUTOB" + String.valueOf(System.currentTimeMillis()).substring(6);
        g.enterBatch(batch);
        String expiry = g.enterExpiry(LocalDate.of(today.getYear() + 4, 12, 31));
        check("Enter batch number and expiry date", "Type the batch; type the expiry date (no calendar on this box)",
                "Both are entered", !expiry.isEmpty(), batch + " / " + expiry);
        int lines = g.enterFocAndEnter(FOC);
        check("Enter FOC and press Enter", "Type " + FOC + " in FOC and press Enter", "The line is added",
                lines == 1, lines == 1 ? g.lineText() : lines + " line(s): " + g.messages());
        if (lines == 0) { addSummary("Result", "FAILED - the line was not added"); return; }

        int copied = g.copyBatch();
        check("Copy batch", "Click Copy batch on the line", "A second line is added", copied == 2, copied + " line(s)");
        if (copied > 1) {
            int left = g.deleteLastLine();
            check("Delete the line", "Click Delete on the copied line", "One line is left", left == 1, left + " line(s)");
        }

        boolean ticked = g.tickLineCheckbox();
        check("In the list of items, tick the checkbox", "Tick the Returnable box of the line", "The box is ticked", ticked,
                ticked ? "Ticked" : "Did not stay ticked");

        int tabs = page.context().pages().size();
        g.save();
        String toast = g.messages();
        check("Click Save", "Click Save", "The GRN is saved", g.saveSucceeded(), g.lastSaveHttp);
        report(PdfReport.capture(page, tabs, 20000), "Verify the report is generated in another tab", "Look for the GRN report");
        check("Verify success toast message", "Read the message shown after Save", "A success message",
                toast.toLowerCase().contains("success"), toast.isEmpty() ? "No message appeared" : toast);
        if (!g.saveSucceeded()) { addSummary("Result", "FAILED - not saved: " + g.lastSaveHttp); return; }
        String number = g.lastGrnNo;

        g.navigateViaMenu();
        g.search(today, tomorrow);
        boolean listed = g.listed(number);
        check("The saved GRN is listed", "Search today's GRNs", number + " is listed", listed,
                listed ? g.rowText(number) : "Not listed");
        if (!listed) { addSummary("Result", "FAILED - " + number + " is not listed"); return; }
        String line = g.selectRow(number);
        check("Open the GRN's line", "Click the GRN", "Its item is listed below", line.contains(batch),
                line.isEmpty() ? "No item line" : line);

        String file = g.export();
        check("[Button] Export", "Click Export", "A file is downloaded", !file.isEmpty(), file.isEmpty() ? "No file" : file);

        boolean edit = g.openUpdate();
        check("[Button] Update GRN", "Select the GRN and click Update GRN", "The update form opens", edit, page.url());
        if (edit) {
            boolean back = g.back();
            check("[Button] Back", "Click Back", "Returns to the list", back, page.url());
        }

        g.navigateViaMenu();
        g.search(today, tomorrow);
        g.click("Consignment");
        int consignment = g.search();
        check("[Toggle] Consignment", "Click Consignment and Search", "Only consignment GRNs are listed",
                !g.listed(number), consignment + " row(s)");
        g.click("GRN");
        g.search();

        g.selectRow(number);   // Approve answers "Please Select GRN" unless the row is selected
        g.approve(number);
        g.search();
        String by = g.listed(number) ? g.approvedBy(number) : "";
        check("[Checkbox] Approve", "Tick Approve on the new GRN", "Approved by is filled", !by.isEmpty(),
                by.isEmpty() ? "Not approved: " + g.lastMessage : "Approved by " + by);
        g.selectRow(number);
        report(g.print(), "[Button] Print", "Select the approved GRN and click Print");
        report(g.printLine(), "[Button] Print on the item line", "Click Print on the item line (barcode label)");
        if (g.lineAttachmentEnabled()) {
            String attachment = g.openLineAttachment();
            check("[Button] Attachment on the item line", "Click Attachment on the item line", "The document dialog opens",
                    !attachment.isEmpty(), attachment.isEmpty() ? "No dialog" : attachment.substring(0, Math.min(150, attachment.length())));
        } else {
            step(page, "[Button] Attachment on the item line", "Look at Attachment on the item line", "-",
                    "The button is disabled for this GRN, even after approval", "SKIPPED");
        }


        g.navigateViaMenu();
        g.search(today, tomorrow);
        String byStore = g.filterStore(STORE);
        g.search();
        check("[Filter] Store", "Choose the GRN's store and Search", number + " is listed",
                !byStore.isEmpty() && g.listed(number), byStore + ": " + (g.listed(number) ? "listed" : "not listed"));
        String own = g.filterSupplier(SUPPLIER);
        g.search();
        check("[Filter] Supplier", "Choose the GRN's supplier and Search", number + " is listed",
                !own.isEmpty() && g.listed(number), own + ": " + (g.listed(number) ? "listed" : "not listed"));
        String other = g.filterSupplier("SANCY BERHAD");
        g.search();
        check("[Filter] Other supplier", "Choose another supplier and Search", number + " is left out",
                !other.equals(own) && !g.listed(number), other + ": " + (g.listed(number) ? "still listed" : "left out"));
        g.filterSupplier(SUPPLIER);
        String otherItem = g.filterItem("Panadeine");     // the saved GRN does not carry this item
        g.search();
        check("[Filter] Item", "Choose an item the GRN does not have and Search", number + " is left out",
                !otherItem.isEmpty() && !g.listed(number),
                otherItem.isEmpty() ? "No item was offered"
                        : g.listed(number) ? number + " is still listed although it has no " + otherItem : "Left out");

        freshPage(g);
        saveServices(g, today, tomorrow);
        savePurchaseOrderGrn(g, today, tomorrow);
        cancelSecondGrn(g, today, tomorrow);
        freshPage(g);
        convertConsignment(g, today, tomorrow);

        addSummary("GRN no.", number);
        addSummary("Supplier / store / PR type", supplier + " / " + store + " / " + pr);
        addSummary("Item", picked + " x " + QUANTITY + " (FOC " + FOC + ")");
        addSummary("Batch / expiry", batch + " / " + expiry);
    }

    /** Signs in again on a newly loaded page: after about 15 minutes on one page the browser tab ran out of memory and crashed. */
    private void freshPage(com.kpj.pages.Inventory_page.Purchase_page.GRN g) {
        g.closeReportTabs();
        page.navigate("about:blank");
        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        page.waitForTimeout(3000);
    }

    /** An approved GRN cannot be cancelled, so a second one is saved and cancelled without approving it. */
    private void cancelSecondGrn(com.kpj.pages.Inventory_page.Purchase_page.GRN g, LocalDate today, LocalDate tomorrow) {
        g.closeReportTabs();
        g.navigateViaMenu();
        g.clickNew();
        g.chooseSupplier(SUPPLIER);
        g.chooseStore(STORE);
        g.choosePrType(PR_TYPE);
        String stamp = String.valueOf(System.currentTimeMillis()).substring(6);
        g.enterInvoiceNo("AUTOCAN" + stamp);
        g.pickInvoiceDate(today);
        g.searchAndPickItem(ITEM);
        g.enterQuantityAndEnter(QUANTITY);
        g.enterBatch("AUTOC" + stamp);
        g.enterExpiry(LocalDate.of(today.getYear() + 4, 12, 31));
        g.enterFocAndEnter(FOC);
        g.save();
        String second = g.lastGrnNo;
        check("Save a second GRN to cancel", "Fill a new GRN and click Save", "The GRN is saved", g.saveSucceeded(),
                g.saveSucceeded() ? second : g.lastSaveHttp);
        if (!g.saveSucceeded()) return;
        page.waitForTimeout(3000);          // its report tab opens a moment later
        g.closeReportTabs();

        g.navigateViaMenu();
        g.search(today, tomorrow);
        if (g.listed(second)) {
            updateGrn(g, second, today, tomorrow);
            g.navigateViaMenu();
            g.search(today, tomorrow);
        }
        boolean listed = g.listed(second);
        String dialog = "";
        if (listed) {
            g.selectRow(second);            // Cancel answers "Please Select GRN" unless the row is selected
            dialog = g.openCancel(second);
        }
        boolean opened = dialog.contains("Cancel GRN");
        check("[Checkbox] Cancel", "Select the unapproved GRN and tick Cancel", "The app asks for a remark", opened,
                !listed ? second + " is not listed" : dialog.isEmpty() ? "No dialog: " + g.messages() : dialog);
        if (!opened) return;
        String empty = g.confirmCancel("");
        check("Cancel without a remark", "Click OK with Remark empty", "A message that asks for the remark",
                empty.toLowerCase().contains("remark"), empty.isEmpty() ? "No message appeared" : empty);
        String remark = "Automation test cancel";
        String done = g.confirmCancel(remark);
        check("Cancel with a remark", "Type the remark and click OK", "A success message",
                done.toLowerCase().contains("success"), done.isEmpty() ? "No message appeared" : done);
        g.search();
        String shown = g.listed(second) ? g.cancelledRemark(second) : "";
        check("The GRN is cancelled in the list", "Search again and read the row", "Cancelled remark is " + remark,
                shown.equals(remark), shown.isEmpty() ? "No cancelled remark" : second + ": " + shown);
        addSummary("Cancelled GRN", second);
    }

    /** Convert into GRN works on consignment GRNs only, so one is saved with PR type Consignment. */
    private void convertConsignment(com.kpj.pages.Inventory_page.Purchase_page.GRN g, LocalDate today, LocalDate tomorrow) {
        g.navigateViaMenu();
        g.clickNew();
        g.choosePrType("Consignment");
        g.chooseStore(STORE);
        g.chooseSupplier(SUPPLIER);
        String stamp = String.valueOf(System.currentTimeMillis()).substring(6);
        g.enterInvoiceNo("AUTOCONS" + stamp);
        g.pickInvoiceDate(today);
        String item = g.searchAndPickItem(CONSIGNMENT_ITEM);
        g.enterQuantityAndEnter("1");
        g.enterBatch("AUTOK" + stamp);
        g.enterExpiry(LocalDate.of(today.getYear() + 4, 12, 31));
        g.enterFocAndEnter("0");
        g.save();
        String number = g.lastGrnNo;
        check("[Consignment] Save a consignment GRN", "New GRN with PR type Consignment and item " + CONSIGNMENT_ITEM + ", Save",
                "The GRN is saved", g.saveSucceeded(),
                g.saveSucceeded() ? number + " - " + item : item.isEmpty() ? "No item was offered" : g.lastSaveHttp);
        if (!g.saveSucceeded()) return;
        page.waitForTimeout(3000);
        g.closeReportTabs();

        g.navigateViaMenu();
        g.click("Consignment");
        g.search(today, tomorrow);
        boolean withoutStore = g.listed(number);
        check("[Consignment] Search without a Store", "Click Consignment and Search with Store empty", number + " is listed",
                withoutStore, withoutStore ? "Listed" : "Not listed");
        String store = g.filterStore(STORE);
        g.search();
        boolean withStore = g.listed(number);
        check("[Consignment] Search with the Store", "Choose the Store and Search", number + " is listed", withStore,
                store + ": " + (withStore ? "listed" : "not listed"));
        if (!withStore) return;

        String saved = g.selectRow(number);
        check("[Consignment] The item is saved", "Select the GRN and look at its item line", "The item line is shown", saved.contains(CONSIGNMENT_ITEM),
                saved + (saved.contains(CONSIGNMENT_ITEM) ? "" : " - the screen sent: " + g.lastSent));
        String answer = g.approve(number);
        g.search();
        String by = g.listed(number) ? g.approvedBy(number) : "";
        check("[Consignment] Approve", "Tick Approve on the consignment GRN", "Approved by is filled", !by.isEmpty(),
                by.isEmpty() ? "Not approved: " + answer : "Approved by " + by);

        g.selectRow(number);
        boolean form = g.openConvert();
        check("[Button] Convert into GRN", "Select the consignment GRN and click Convert into GRN", "The convert form opens",
                form, form ? page.url() : "The form did not open: " + g.messages());
        if (form) {
            int items = g.lines();
            check("Convert into GRN - items", "Look at List of items", "The consignment GRN's item is filled in", items > 0,
                    items > 0 ? g.lineText() : "List of items is empty");
            if (items > 0) {
                g.choosePrType(PR_TYPE);
                g.save();
                check("Convert into GRN - Save", "Select the PR type and click Save", "The GRN is saved", g.saveSucceeded(),
                        g.saveSucceeded() ? g.lastGrnNo : g.lastSaveHttp + " " + g.messages());
                page.waitForTimeout(3000);
                g.closeReportTabs();
            }
        }

        if (!by.isEmpty()) {
            step(page, "[Consignment] Cancel", "Not clicked", "-", "An approved GRN cannot be cancelled", "SKIPPED");
        } else {
            g.navigateViaMenu();
            g.click("Consignment");
            g.filterStore(STORE);
            g.search(today, tomorrow);
            String done = "";
            if (g.listed(number)) {
                g.selectRow(number);
                done = g.openCancel(number).contains("Cancel GRN") ? g.confirmCancel("Automation test cancel") : "No remark dialog";
            }
            check("[Consignment] Cancel", "Tick Cancel, type a remark and click OK", "A success message",
                    done.toLowerCase().contains("success"), done.isEmpty() ? "No message appeared" : done);
        }
        addSummary("Consignment GRN", number);
    }

    /** Services request type: an item without stock, saved with a batch number (Save refuses the line without one). */
    private void saveServices(com.kpj.pages.Inventory_page.Purchase_page.GRN g, LocalDate today, LocalDate tomorrow) {
        g.navigateViaMenu();
        g.clickNew();
        g.chooseSupplier(SUPPLIER);
        g.choosePrType(PR_TYPE);
        g.click("Services");                // clears the Store, so the Store is chosen after it
        g.chooseStore(STORE);
        String stamp = String.valueOf(System.currentTimeMillis()).substring(6);
        g.enterInvoiceNo("AUTOSRV" + stamp);
        g.pickInvoiceDate(today);
        String item = g.searchAndPickItem(SERVICE_ITEM);
        g.enterQuantity("1");
        int lines = item.isEmpty() ? 0 : g.enterFocAndEnter("0");
        check("[Services] Add a service item", "Choose Services, search " + SERVICE_ITEM + ", quantity 1, press Enter",
                "The item is added to the list", lines > 0, item.isEmpty() ? "No item was offered" : item + ", " + lines + " line(s)");
        if (lines == 0) return;
        g.fillLine("Batch number", "SRV" + stamp);
        g.save();
        String number = g.lastGrnNo;
        check("[Services] Click Save", "Enter the batch number on the line and click Save", "The Services GRN is saved",
                g.saveSucceeded(), g.saveSucceeded() ? number : g.lastSaveHttp + " " + g.messages());
        if (!g.saveSucceeded()) return;
        page.waitForTimeout(3000);
        g.closeReportTabs();
        g.navigateViaMenu();
        g.search(today, tomorrow);
        boolean listed = g.listed(number);
        check("[Services] The saved GRN is listed", "Search in the list", number + " is listed", listed,
                listed ? g.rowText(number) : "Not listed");
        addSummary("Services GRN", number);
    }

    /** Receives an order made by the Purchase Order script; an order of anyone else is never used. */
    private void savePurchaseOrderGrn(com.kpj.pages.Inventory_page.Purchase_page.GRN g, LocalDate today, LocalDate tomorrow) {
        g.navigateViaMenu();
        g.clickNew();
        g.click("Purchase order");
        g.chooseStore(STORE);
        g.chooseSupplier(SUPPLIER);
        g.choosePrType("Inventory");
        String dialog = g.openDialog("PO Listing");
        String item = dialog.isEmpty() ? "" : g.pickOwnPurchaseOrder(today.minusMonths(1));
        if (item.isEmpty()) {
            step(page, "[Purchase order] Select the order", "Open PO Listing and Search", "An order of the Purchase Order script is listed",
                    dialog.isEmpty() ? "PO Listing did not open: " + g.messages()
                            : "None is open: run the PurchaseOrder script first (other people's orders are not received)",
                    dialog.isEmpty() ? "FAIL" : "SKIPPED");
            if (!dialog.isEmpty()) g.pressInDialog("Cancel");
            return;
        }
        g.pressInDialog("OK");
        int lines = g.lines();
        check("[Purchase order] Select the order", "PO Listing: tick the order and its item, click OK", "The item is on the form",
                lines > 0, lines > 0 ? item : "No line was added");
        if (lines == 0) return;
        String stamp = String.valueOf(System.currentTimeMillis()).substring(6);
        g.enterInvoiceNo("AUTOPO" + stamp);
        g.pickInvoiceDate(today);
        String by = g.chooseReceivedBy("Employee 1301");      // OK in PO Listing empties Received by
        g.fillLine("Batch number", "AUTOPO" + stamp);
        String expiry = g.fillLine("Expiry date", LocalDate.of(today.getYear() + 4, 12, 31)
                .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));     // no calendar on this box either
        g.save();
        String number = g.lastGrnNo;
        check("[Purchase order] Click Save", "Enter invoice, Received by (" + by + "), batch, expiry " + expiry + " and click Save",
                "The GRN is saved", g.saveSucceeded(), g.saveSucceeded() ? number : g.lastSaveHttp + " " + g.messages());
        if (!g.saveSucceeded()) return;
        page.waitForTimeout(3000);
        g.closeReportTabs();
        g.navigateViaMenu();
        g.search(today, tomorrow);
        String row = g.listed(number) ? g.rowText(number) : "";
        check("[Purchase order] The saved GRN is listed", "Search in the list", number + " is listed as Against PO",
                row.contains("Against PO"), row.isEmpty() ? "Not listed" : row);
        addSummary("GRN against purchase order", number);
    }

    /** Changes the quantity of an unapproved GRN of this run and saves it. */
    private void updateGrn(com.kpj.pages.Inventory_page.Purchase_page.GRN g, String number, LocalDate today, LocalDate tomorrow) {
        g.selectRow(number);
        if (!g.openUpdate()) {
            check("[Update GRN] Open", "Select the GRN and click Update GRN", "The update form opens", false, page.url());
            return;
        }
        for (int i = 0; i < 20 && g.lineValue("Purchase price").isEmpty(); i++) page.waitForTimeout(700);
        if (g.lineValue("Purchase price").isEmpty()) {
            check("[Update GRN] Open", "Select the GRN and click Update GRN", "The item is shown on the form", false, "No item line");
            return;
        }
        g.enterRemark("Automation update");
        g.fillLine("Quantity", "12");
        String message = g.messages();
        double price = Double.parseDouble(g.lineValue("Purchase price"));
        String net = g.lineValue("Net amount");
        String wanted = String.format(java.util.Locale.ROOT, "%.2f", 12 * price);
        boolean same = !net.isEmpty() && Math.abs(Double.parseDouble(net.replace(",", "")) - 12 * price) < 0.01;
        check("[Update GRN] Change the quantity", "Change Quantity from " + QUANTITY + " to 12", "Net amount becomes " + wanted,
                same, "Net amount " + net + (message.isEmpty() ? "" : "; message: " + message));
        g.save();
        boolean saved = g.lastSaveHttp.startsWith("200");
        check("[Update GRN] Click Save", "Click Save", "The update is saved", saved, g.lastSaveHttp);
        page.waitForTimeout(3000);
        g.closeReportTabs();
        g.navigateViaMenu();
        g.search(today, tomorrow);
        String line = g.listed(number) ? g.selectRow(number) : "";
        check("[Update GRN] The new quantity is in the list", "Search and select the GRN", "Quantity is 12", line.contains(" 12 "),
                line.isEmpty() ? "Not listed" : line);
    }
}
