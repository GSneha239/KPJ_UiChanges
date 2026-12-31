package com.kpj.tests.Inventory_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

// The page object is named CurrentItemStock — referenced by its fully-qualified name.

/**
 * Inventory &gt; <b>Current Item Stock</b> &gt; <b>Print Item Label</b>.
 *
 * <ol>
 *   <li>Open <b>Inventory</b> → <b>Current Item Stock</b>.</li>
 *   <li>Select a row of the stock list by <b>clicking</b> it.</li>
 *   <li>Click <b>Print Item Label</b> and verify the item label is generated.</li>
 * </ol>
 *
 * <p>The label is a new tab (an HTML page, {@code frmcurrentstockbarcodeReport.aspx}, titled "Item Label"), not a PDF. It is
 * verified on what it shows: it must open, carry a loaded QR image, and show the SELECTED row's item code, batch code and item
 * name — so a label for some other item would fail. The test takes the first stock line that has an item code and a batch code;
 * no item is hardcoded.</p>
 *
 * <p>Then the full flow on the test's OWN stock: a new batch of 10 is saved in Opening Balance, found here with the filters, its label is
 * printed, it is exported, and that batch alone is frozen and recalled (Freeze &amp; Recall, Recall management). No other batch is changed.</p>
 *
 * <p>Printing a label also records the item's barcode image on the server (a second call, answered "already …" on a repeat),
 * so a repeat run is harmless.</p>
 */
public class CurrentItemStockPrintItemLabel extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private static final String QTY = "10";

    private InventorySteps s;
    private PurchaseUi ui;
    private com.kpj.pages.Inventory_page.CurrentItemStock cis;
    private String batch = "";

    public CurrentItemStockPrintItemLabel() { super("Inventory_CurrentItemStock_PrintItemLabel"); }

    public static void main(String[] args) {
        CurrentItemStockPrintItemLabel t = new CurrentItemStockPrintItemLabel();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Inventory - Current Item Stock - Print Item Label", "Inventory > Current Item Stock > Print Item Label",
                "Select a stock row by clicking it, click Print Item Label and verify the item label (a new tab with the QR and the selected "
                        + "item's code, batch and name) is generated. &#9888; Then saves a REAL opening balance of a new batch, finds it here, "
                        + "exports it and freezes / recalls that batch only.");
        s = new InventorySteps(this);
        ui = s.ui;

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        cis = new com.kpj.pages.Inventory_page.CurrentItemStock(page);

        // 1) Inventory > Current Item Stock
        boolean on = cis.navigateViaMenu();
        step(page, "Open Current Item Stock", "Click Inventory -> Current Item Stock", "The Current Item Stock list is shown with stock lines",
                on ? "Opened " + page.url() + " — " + cis.stockRows() + " stock line(s) on the first page"
                   : "Did NOT reach the screen with stock (" + page.url() + ")", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Current Item Stock not reached"); return; }

        s.refused("Print item label without selecting a row", "Print item label", "select");
        s.refused("Freeze & Recall without selecting a row", "Freeze & Recall", "select");
        s.refused("Recall management without selecting a row", "Recall management", "select");
        s.refused("Print shelf label without selecting a row", "Print shelf label", "select");

        // 2) select a row by clicking it
        String selected = cis.selectRowByClick();
        step(page, "Select a row by clicking it", "Click a row in the stock list", "The row is selected",
                selected.isEmpty() ? "No row could be selected" : selected, selected.isEmpty() ? "FAIL" : "PASS");
        if (selected.isEmpty()) { addSummary("Result", "FAILED — no row could be selected"); return; }

        // 3) Print Item Label -> the label opens in a new tab
        String label = cis.clickPrintItemLabelAndVerify();
        boolean ok = cis.labelOk;
        // the label's own picture when there is one, else the screen as it stands
        if (cis.labelPng != null && cis.labelPng.length > 0) {
            step(cis.labelPng, "Click Print Item Label — verify the item label is generated", "Click Print Item Label for the selected row",
                    "An Item Label tab opens with the QR and the selected item's code, batch and name",
                    (ok ? "PASSES because " : "FAILS because ") + label, ok ? "PASS" : "FAIL");
        } else {
            step(page, "Click Print Item Label — verify the item label is generated", "Click Print Item Label for the selected row",
                    "An Item Label tab opens with the QR and the selected item's code, batch and name",
                    (ok ? "PASSES because " : "FAILS because ") + label, ok ? "PASS" : "FAIL");
        }

        addSummary("Selected row", cis.lastRow);
        addSummary("Item", cis.lastItemCode + " — " + cis.lastItemName + " (batch " + cis.lastBatch + ", " + cis.lastStore + ")");
        addSummary("Item label", cis.lastLabelUrl.isEmpty() ? "(none)" : cis.lastLabelUrl);
        addSummary("Result", ok ? "Item label generated" : "Item label NOT verified — " + label);

        s.run(this::ownStock);
    }

    // ---- the test's own batch -------------------------------------------------------------------------------------

    private void ownStock() {
        saveStock();
        s.must("Open Current Item Stock again", "Open /inventory/current-stock", "The screen is shown", s.open("/inventory/current-stock"), page.url());
        Locator row = findBatch();
        String available = ui.cell(row, "Available Stock").replace(",", "").replaceAll("\\.0+$", "");
        s.check("The stock is correct", "Look at Available Stock of batch " + batch, QTY, QTY.equals(available), available + " in " + ui.cell(row, "Store Name") + ", expiry " + ui.cell(row, "Expiry Date"));
        listTools();

        String selected = cis.selectRowByClick();
        s.must("Select the new batch", "Click its row", "Batch " + batch + " is selected", cis.lastBatch.equals(batch) && !selected.isEmpty(), selected);
        String label = cis.clickPrintItemLabelAndVerify();
        if (cis.labelPng != null && cis.labelPng.length > 0) step(cis.labelPng, "Print the new batch's item label", "Click Print item label", "The label shows its code, batch and name", label, cis.labelOk ? "PASS" : "FAIL");
        else s.check("Print the new batch's item label", "Click Print item label", "The label shows its code, batch and name", cis.labelOk, label);
        shelfLabel();
        int tabs = page.context().pages().size();
        page.locator("main .page-header button").first().click();
        s.reportTab("Print the stock report", "Click Print (top right)", tabs);
        freezeAndRecall();
    }

    /** Inventory > Opening Balance: 10 units of an item in a new batch. */
    private void saveStock() {
        com.kpj.pages.Inventory_page.OpeningBalance ob = new com.kpj.pages.Inventory_page.OpeningBalance(page);
        batch = "CS" + String.format("%05d", Math.abs(System.nanoTime() % 100000));
        String expiry = java.time.LocalDate.now().plusYears(2).format(java.time.format.DateTimeFormatter.ofPattern("MM/yy"));
        s.must("[Prepare] Open Opening Balance", "Inventory -> Opening Balance", "The screen is shown", ob.navigateViaMenu(BASE), page.url());
        String said = ob.clickNew();
        s.must("[Prepare] Click New", "Click New", "The entry form opens", ob.newClicked(), said);
        said = ob.clickGetItems();
        s.must("[Prepare] Click Get items", "Click Get items", "The item search opens", ob.itemPickerOpen(), said);
        said = ob.selectPickerStore();
        s.must("[Prepare] Select the Store in the popup", "Choose " + InventorySteps.MAIN, "The store is selected", said.contains(InventorySteps.MAIN), said);
        ob.enterItemCodeAndName(System.getProperty("itemCode", "PH10001068"), "");
        ob.clickSearch();
        String item = ob.tickFirstItem();
        s.must("[Prepare] Tick an item", "Tick the first item, OK", "It is ticked", ob.itemTicked(), item);
        ob.clickOk();
        String details = ob.enterItemDetails("BC" + batch.substring(2), batch, expiry, QTY, "5.00", "8.00");
        s.must("[Prepare] Enter batch, expiry, quantity, cost and MRP", "Batch " + batch + ", expiry " + expiry + ", quantity " + QTY, "All are entered", ob.detailsEntered(), details);
        String toast = ob.saveAndGetToast();
        s.must("[Prepare] Save the opening balance", "Click Save", "A success message is shown", com.kpj.pages.Inventory_page.OpeningBalance.isSuccess(toast), toast + " " + ob.lastSaveHttp);
        ui.closeOtherTabs();
    }

    /** All stores, the batch code, Search. */
    private Locator findBatch() {
        ui.choose("cs-store", 0, InventorySteps.MAIN);
        s.enter("Batch code", "#cs-batch", batch);
        s.clickSearch();
        for (int i = 0; i < 40 && s.rows(0).count() == 0; i++) ui.pause(500);
        int n = s.rows(0).count(), hits = s.rows(0).filter(new Locator.FilterOptions().setHasText(batch)).count();
        s.must("Search by batch code", "Batch code " + batch + ", Search", "Only the new batch is listed", n > 0 && n == hits, hits + " of " + n + " row(s) are batch " + batch + "; " + s.lastSearch + " " + ui.toastNow());
        return s.rows(0).first();
    }

    /** Search box above the list, Item filter, consolidated view, exports. */
    private void listTools() {
        String code = ui.cell(s.rows(0).first(), "Item Code"), name = ui.cell(s.rows(0).first(), "Item Name");
        Locator quick = page.locator("#cs-q");
        quick.fill("no such stock");
        ui.pause(800);
        int none = s.rows(0).count();
        quick.fill(code);
        ui.pause(800);
        s.check("Search the list", "Type a text that does not exist, then " + code, "No row, then the batch's row", none == 0 && s.rows(0).count() == 1, none + " row(s), then " + s.rows(0).count());
        quick.fill("");

        s.enter("Item", "#cs-item", name);
        s.clickSearch();
        for (int i = 0; i < 30 && s.rows(0).count() == 0; i++) ui.pause(500);
        s.check("Search by item and batch", "Item " + name + ", batch " + batch + ", Search", "The batch is listed", s.rows(0).filter(new Locator.FilterOptions().setHasText(batch)).count() == 1, s.rows(0).count() + " row(s) " + ui.toastNow());

        Locator consolidated = page.locator("main label:has-text('Consolidated stock') input").first();
        consolidated.check();
        ui.pause(5000);
        boolean column = page.locator("main table").first().locator("thead").innerText().toLowerCase().contains("opening balance quantity");
        s.check("Consolidated stock", "Tick Consolidated stock", "The Opening Balance columns are shown", column, column ? s.rows(0).count() + " row(s)" : "The columns are missing");
        consolidated.uncheck();
        ui.pause(5000);

        for (String kind : new String[]{"CSV", "Excel"}) {
            String file = "";
            try {
                com.microsoft.playwright.Download d = page.waitForDownload(new com.microsoft.playwright.Page.WaitForDownloadOptions().setTimeout(25000), () -> ui.button(kind).click());
                long size = java.nio.file.Files.size(d.path());
                String text = kind.equals("CSV") ? java.nio.file.Files.readString(d.path()) : batch;
                file = size > 0 && text.contains(batch) ? d.suggestedFilename() + ", " + size + " bytes" : "";
                if (file.isEmpty()) System.out.println("export " + kind + ": " + size + " bytes without the batch");
            } catch (Exception e) { System.out.println("export " + kind + ": " + PurchaseUi.firstLine(e)); }
            s.check("Export " + kind, "Click " + kind, "A file with the listed stock is downloaded", !file.isEmpty(), file.isEmpty() ? "No file with the batch. " + ui.toastNow() : file);
            ui.closeOtherTabs();
        }
        int tabs = page.context().pages().size();
        ui.button("PDF").click();
        for (int i = 0; i < 24 && page.context().pages().size() == tabs; i++) ui.pause(500);
        ui.pause(1500);
        String view = "";
        if (page.context().pages().size() > tabs) try {
            view = PurchaseUi.clean(page.context().pages().get(tabs).locator("body").innerText(new Locator.InnerTextOptions().setTimeout(8000)));
        } catch (Exception e) { view = PurchaseUi.firstLine(e); }
        s.check("Export PDF", "Click PDF", "The print view opens with the listed stock", view.contains(batch), view.isEmpty() ? "No print view opened " + ui.toastNow() : view.substring(0, Math.min(200, view.length())));
        ui.closeOtherTabs();
    }

    /** Opens the label, or says that the item has no rack and shelf. */
    private void shelfLabel() {
        int tabs = page.context().pages().size();
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(500);
        ui.button("Print shelf label").click();
        String said = "";
        for (int i = 0; i < 20 && said.isEmpty() && page.context().pages().size() == tabs; i++) { ui.pause(400); said = ui.toastNow(); }
        if (page.context().pages().size() > tabs) s.reportTab("Print shelf label", "Click Print shelf label", tabs);
        else s.check("Print shelf label", "Click Print shelf label", "The label opens, or a message says the item has no rack and shelf", said.toLowerCase().contains("shelf"), said.isEmpty() ? "Nothing happens" : said);
    }

    /** Freezes the test's own batch and records one quarantined unit. */
    private void freezeAndRecall() {
        Locator row = findBatch();
        String selected = cis.selectRowByClick();
        s.must("[Freeze] Select the new batch", "Click its row", "Batch " + batch + " is selected", cis.lastBatch.equals(batch) && row.innerText().contains(batch) && !selected.isEmpty(), selected);
        ui.button("Freeze & Recall").click();
        for (int i = 0; i < 16 && !s.dialogOpen(); i++) ui.pause(500);
        s.must("[Freeze] Click Freeze & Recall", "Click Freeze & Recall", "The remark popup opens", page.locator("#cs-fr:visible").count() > 0, s.dialogOpen() ? "Popup open" : ui.toastNow());
        page.locator("#cs-fr").fill("Automated freeze of the test's own batch");
        String said = s.pressAndRead(s.dialogButton("OK"));
        s.must("[Freeze] Enter the remark and click OK", "Remark, OK", "A success message is shown", PurchaseUi.isSuccess(said), said + (s.serverSaid.isEmpty() ? "" : "; server: " + s.serverSaid));

        Locator recall = page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Recall & Reconciliation"));
        for (int i = 0; i < 20 && recall.count() == 0; i++) ui.pause(500);
        s.must("[Recall] The Product Recall window opens", "Wait after freezing", "It opens for batch " + batch, recall.count() > 0 && recall.last().innerText().contains(batch), recall.count() == 0 ? "Not opened" : text(recall.last(), 200));
        Locator patients = recall.last().locator("[role=tab]").filter(new Locator.FilterOptions().setHasText("Patients Dispensed"));
        patients.first().click();
        ui.pause(900);
        s.check("[Recall] Tab Patients Dispensed", "Click the tab", "No patient got this new batch", patients.first().innerText().contains("(0)"), PurchaseUi.clean(patients.first().innerText()));
        Locator stores = recall.last().locator("[role=tab]").filter(new Locator.FilterOptions().setHasText("Stock by Store"));
        stores.first().click();
        ui.pause(900);
        String held = PurchaseUi.clean(stores.first().innerText()), table = PurchaseUi.clean(recall.last().locator("table").last().innerText());
        boolean inStore = s.check("[Recall] Tab Stock by Store", "Click the tab", InventorySteps.MAIN + " with " + QTY + " unit(s) on hand", table.contains(InventorySteps.MAIN) && table.contains(QTY), held + ": " + table);

        recall.last().locator("[role=tab]").filter(new Locator.FilterOptions().setHasText("Return / Quarantine")).first().click();
        ui.pause(900);
        Locator record = recall.last().locator("button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*Record\\s*$"))).first();
        record.click();
        ui.pause(1200);
        String asked = ui.toastNow();
        s.check("[Recall] Record without a store", "Click Record", "A message asks for the store", asked.toLowerCase().contains("store"), asked.isEmpty() ? "No message" : asked);
        if (!inStore) s.skipped("[Recall] Quarantine one unit", "Quarantine, store, quantity 1, Record", "The action is recorded", "The Store list is empty because Stock by Store shows no store for this batch");
        else {
            page.locator("#ra-type").selectOption("QUARANTINED");
            String store = ui.choose("ra-store", 0, InventorySteps.MAIN);
            page.locator("#ra-qty").fill("1");
            page.locator("#ra-rem").fill("Automated quarantine");
            said = s.pressAndRead(record);
            ui.pause(1500);
            boolean listed = recall.last().locator("table tbody tr").filter(new Locator.FilterOptions().setHasText("Automated quarantine")).count() > 0;
            s.check("[Recall] Quarantine one unit", "Quarantine, " + store + ", quantity 1, Record", "It is recorded and listed", said.toLowerCase().contains("recorded") && listed, said + (listed ? "; listed" : "; not in the list"));
        }
        recall.last().locator("button[aria-label*='lose' i]").first().click();
        ui.pause(1000);

        findBatch();
        cis.selectRowByClick();
        ui.button("Recall management").click();
        for (int i = 0; i < 20 && recall.count() == 0; i++) ui.pause(500);
        s.check("[Recall] Open Recall management", "Select the frozen batch, Recall management", "The Product Recall window shows batch " + batch, recall.count() > 0 && recall.last().innerText().contains(batch), recall.count() == 0 ? "Not opened " + ui.toastNow() : text(recall.last(), 200));
    }

    private static String text(Locator box, int max) {
        String t = PurchaseUi.clean(box.innerText());
        return t.substring(0, Math.min(max, t.length()));
    }
}
