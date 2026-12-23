package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Inventory &gt; Purchase &gt; Auto PO in the new nHIS UI: Date, Store, Search &gt; "Auto PO details" (items at or below
 * re-order level) &gt; tick a row (the supplier fills in) &gt; PO quantity &gt; Generate PO.
 */
public class AutoMultiplePO extends BasePage {

    private static final String ROUTE = "/inventory/auto-po";

    private final PurchaseUi ui;

    public AutoMultiplePO(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public String lastStore = "", lastItem = "", lastSupplier = "", lastSaveHttp = "", lastDiagnostics = "";
    public int lastSearchStatus = 0;

    public boolean navigateViaMenu() { return ui.open(ROUTE) && ui.ready("Generate PO"); }

    /** Picks today in the Date box from its calendar; returns what the box then shows. */
    public String pickToday() {
        return ui.pickDate("ap-date", LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
    }

    /** Chooses the named store if the list offers it; returns what was chosen. */
    public String selectStore(String name) {
        lastStore = ui.choose("ap-store", 0, name);
        return lastStore;
    }

    public String selectStoreAt(int k) {
        lastStore = ui.choose("ap-store", k);
        return lastStore;
    }

    /** Clicks Search, waits for the item list to answer and returns the number of rows. */
    public int clickSearch() {
        lastSearchStatus = 0;
        try {
            lastSearchStatus = page.waitForResponse(r -> r.url().contains("/api/inventory/auto-po/items"),
                    new Page.WaitForResponseOptions().setTimeout(60000), () -> ui.button("Search").click()).status();
        } catch (Exception e) {
            System.out.println("AutoMultiplePO: Search got no answer - " + PurchaseUi.firstLine(e));
        }
        ui.pause(1500);
        return itemRowCount();
    }

    public int itemRowCount() { return ui.listRows().count(); }

    public List<String> headers() {
        List<String> out = new ArrayList<>();
        for (String h : page.locator("main table").first().locator("thead th").allInnerTexts())
            if (!PurchaseUi.clean(h).isEmpty()) out.add(PurchaseUi.clean(h));
        return out;
    }

    private Locator row(int index) { return ui.listRows().nth(index); }

    public String itemOfRow(int index) { return ui.cell(row(index), "Item code") + " " + ui.cell(row(index), "Item name"); }

    public String tickRow(int index) {
        row(index).locator("input[aria-label^='Select ']").first().check();
        ui.pause(2500);
        lastItem = itemOfRow(index);
        return lastItem;
    }

    public long tickedCount() {
        return page.locator("main tbody input[aria-label^='Select ']").all().stream().filter(Locator::isChecked).count();
    }

    public void tickAll(boolean on) {
        Locator all = page.locator("main input[aria-label='Select all items']").first();
        if (on) all.check(); else all.uncheck();
        ui.pause(2500);
    }

    public String supplierOfRow(int index, int seconds) {
        String s = "";
        for (long end = System.currentTimeMillis() + seconds * 1000L; System.currentTimeMillis() < end; ui.pause(500)) {
            s = ui.cell(row(index), "Supplier");
            if (!s.isEmpty() && !s.matches("(?i)^-*\\s*select.*")) break;
        }
        lastSupplier = s.matches("(?i)^-*\\s*select.*") ? "" : s;
        return lastSupplier;
    }

    public String enterPoQuantity(int index, String quantity) {
        Locator box = row(index).locator("input[aria-label^='PO quantity']").first();
        String entered = ui.fill(box, quantity);
        box.press("Tab");
        ui.pause(1500);
        return entered;
    }

    public String netAmount(int index) { return ui.cell(row(index), "Net amount"); }

    /** The row's Remove button takes the item out of this list only (nothing is saved). */
    public void removeRow(int index) {
        row(index).locator("button[aria-label^='Remove ']").first().click();
        ui.pause(1000);
        Locator yes = ui.confirmYes();
        if (yes.count() > 0) yes.first().click();
        ui.pause(1000);
    }

    public String generatePO() {
        String toast = ui.submit(ui.button("Generate PO"));
        lastSaveHttp = ui.lastHttp;
        lastDiagnostics = ui.lastDiagnostics;
        return toast;
    }

    /** True when the server accepted the conversion, or the screen showed a success message. */
    public boolean generated(String toast) {
        return lastSaveHttp.matches("(?s).*200 POST \\S*auto-po/convert.*\"ok\":true.*") || PurchaseUi.isSuccess(toast);
    }
}
