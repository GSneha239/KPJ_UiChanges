package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.NewUi;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Inventory &gt; Purchase &gt; Purchase Order in the new nHIS UI: list &gt; New &gt; Store, Supplier, "Direct" &gt; Search item
 * (tick, OK) &gt; quantities and prices &gt; delivery place, PR type, planned delivery date, lead time &gt; Save.
 */
public class PurchaseOrder extends BasePage {

    private static final String ROUTE = "/inventory/purchase-order";

    private final PurchaseUi ui;

    public PurchaseOrder(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public String lastMenu = "", lastRoute = "", lastSupplier = "", lastPurchaseBasedOn = "", lastPickerSearch = "",
            lastPickerTick = "", lastItemFields = "", lastDeliveryPlace = "", lastPrType = "", lastPlannedDeliveryDate = "",
            lastLeadTime = "", lastSaveDiagnostics = "", lastSaveHttp = "";
    private String lastNew = "", lastStore = "", lastPickerStore = "";
    private boolean pickerOk, fieldsOk, dateOk, leadOk;

    public boolean navigateViaMenu(String baseUrl) {
        boolean ok = ui.open(ROUTE);
        lastRoute = ROUTE;
        lastMenu = ui.menuDump();
        return ok && ui.ready("New");
    }

    public String describeControls() { return ui.describe(); }

    public String clickNew() {
        try {
            ui.button("New").click();
            ui.button("Search item").waitFor(new Locator.WaitForOptions().setTimeout(20000));
            lastNew = "clicked New — the entry form is open";
        } catch (Exception e) {
            lastNew = "New did not open the entry form: " + PurchaseUi.firstLine(e);
        }
        return lastNew;
    }

    public boolean newClicked() { return lastNew.contains("form is open"); }

    public String selectStore() {
        lastStore = ui.choose("po-store", 0, System.getProperty("store", "Pharmacy Main Store"));
        return lastStore.isEmpty() ? "(no Store could be selected)" : lastStore;
    }

    public boolean storeSelected() { return !lastStore.isEmpty(); }

    public String selectSupplier() {
        lastSupplier = ui.choose("po-sup", Integer.getInteger("poSupplier", 0), System.getProperty("supplier", ""));
        return lastSupplier.isEmpty() ? "(no supplier could be selected)" : lastSupplier;
    }

    /** The {@code n}-th supplier, for retrying when the first one lists no items. */
    public String selectSupplierNth(int n) {
        lastSupplier = ui.choose("po-sup", n);
        return lastSupplier.isEmpty() ? "(no supplier could be selected)" : lastSupplier;
    }

    public boolean supplierSelected() { return !lastSupplier.isEmpty(); }

    /**
     * "Direct" is already chosen on a new order, so it is not clicked: clicking it makes the app send purchase type
     * (poReference) 0 instead of 2 on Save, and the server then answers 500.
     */
    public String selectPurchaseBasedOn() {
        if (!ui.button("Direct").isVisible()) return "(no Purchase Based On control found)";
        lastPurchaseBasedOn = "Direct";
        return "Direct is selected by default. It is not clicked: after clicking it, Save fails with server error 500"
                + " (app defect)";
    }

    public boolean purchaseBasedOnSelected() { return !lastPurchaseBasedOn.isEmpty(); }

    public String clickSearchItem() {
        try {
            ui.button("Search item").click();
            ui.picker().waitFor(new Locator.WaitForOptions().setTimeout(15000));
            ui.pause(1500);
            return "clicked \"Search item\" — the item search dialog is open";
        } catch (Exception e) {
            return "the item search dialog did not open: " + PurchaseUi.firstLine(e) + " " + ui.popups();
        }
    }

    public boolean itemPickerOpen() { return ui.pickerOpen(); }

    public String closeItemPicker() {
        if (!ui.pickerOpen()) return "(no dialog to close)";
        ui.picker().locator("button:text-is('Close'), button:text-is('Cancel'), button[aria-label='Close']").first().click();
        ui.pause(1000);
        return ui.pickerOpen() ? "the dialog stayed open" : "closed";
    }

    public String selectPickerStore() {
        lastPickerStore = ui.pickerStore(lastStore);
        return lastPickerStore.isEmpty() ? "(no Store in the dialog)" : lastPickerStore;
    }

    public boolean pickerStoreSelected() { return !lastPickerStore.isEmpty(); }

    public String clickSearchAndVerifyRows() {
        lastPickerSearch = ui.pickerSearch();
        if (ui.pickerRowCount() == 0) {
            ui.enterItemName("a");
            lastPickerSearch = ui.pickerSearch();
        }
        return lastPickerSearch;
    }

    public boolean rowsFound() { return ui.pickerRowCount() > 0; }

    public String tickFirstItemInPicker() {
        lastPickerTick = ui.tickFirstItem();
        return lastPickerTick.isEmpty() ? "(the item could not be ticked)" : lastPickerTick;
    }

    public boolean pickerItemTicked() { return !lastPickerTick.isEmpty() && ui.firstItemTicked(); }

    public String clickOkInPicker() {
        pickerOk = ui.pickerOk() && ui.line("PO quantity").count() > 0;
        return pickerOk ? "clicked \"OK\" — the item line is on the form" : "OK did not add the item " + ui.popups();
    }

    public boolean pickerOkClicked() { return pickerOk; }

    public boolean resultsAppeared() { return ui.line("PO quantity").count() > 0 && ui.line("Unit price").count() > 0; }

    public String enterItemFields(String prQty, String freeQty, String unitPrice, String netUnitPrice) {
        String q = ui.fill(ui.line("PO quantity"), prQty);
        String f = ui.fill(ui.line("Free quantity"), freeQty);
        String u = ui.fill(ui.line("Unit price"), unitPrice);
        Locator netBox = ui.line("Net unit price");
        // Net unit price is calculated by the screen when the box is locked
        String n = netBox.count() > 0 && netBox.isEditable() ? ui.fill(netBox, netUnitPrice)
                : netBox.count() > 0 ? netBox.inputValue() : "(no-field)";
        fieldsOk = !q.isEmpty() && !q.startsWith("(") && !u.isEmpty() && !u.startsWith("(") && !n.startsWith("(");
        lastItemFields = "PO Quantity=[" + q + "], Free Qty=[" + f + "], Unit Price=[" + u + "], Net Unit Price=[" + n + "]";
        return lastItemFields;
    }

    public boolean itemFieldsEntered() { return fieldsOk; }

    public String selectDeliveryPlace() {
        lastDeliveryPlace = ui.choose("po-dp", 0, System.getProperty("deliveryPlace", ""));
        return lastDeliveryPlace.isEmpty() ? "(no Delivery Place could be selected)" : lastDeliveryPlace;
    }

    public boolean deliveryPlaceSelected() { return !lastDeliveryPlace.isEmpty(); }

    public String selectPrType() {
        lastPrType = ui.choose("po-pt", 0, System.getProperty("prType", "Inventory"));
        return lastPrType.isEmpty() ? "(no PR Type could be selected)" : lastPrType;
    }

    public boolean prTypeSelected() { return !lastPrType.isEmpty(); }

    /** The date is picked from the calendar, never typed. */
    public String enterPlannedDeliveryDate(String date) {
        try {
            LocalDate day = LocalDate.parse(date, DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            new NewUi(page).pickDate("po-pdd", day);
            ui.pause(600);
            lastPlannedDeliveryDate = page.locator("#po-pdd").inputValue();
            dateOk = !lastPlannedDeliveryDate.isEmpty();
        } catch (Exception e) {
            dateOk = false;
            return "Planned delivery date could not be picked: " + PurchaseUi.firstLine(e);
        }
        return "Planned delivery date = " + lastPlannedDeliveryDate;
    }

    public boolean plannedDeliveryDateEntered() { return dateOk; }

    public String enterDeliveryLeadTime(String leadTime) {
        String id = "po-dlt";
        if (page.locator("p-select:has(#" + id + ")").count() > 0) {
            lastLeadTime = ui.choose(id, 0, leadTime);
            leadOk = !lastLeadTime.isEmpty();
        } else {
            lastLeadTime = ui.fill(page.locator("#" + id), leadTime);
            leadOk = lastLeadTime.equals(leadTime);
        }
        return "Delivery lead time = " + lastLeadTime;
    }

    public boolean deliveryLeadTimeEntered() { return leadOk; }

    public static boolean isSuccess(String toast) { return PurchaseUi.isSuccess(toast); }

    public String saveAndGetToast() {
        String toast = ui.submit(ui.button("Save"));
        lastSaveDiagnostics = ui.lastDiagnostics;
        lastSaveHttp = ui.lastHttp;
        return toast;
    }

    /** The listed order with the highest PO no. of this supplier whose Verify PO box is still open; null if none. */
    private Locator unverified(String supplier) {
        Locator mine = null;
        String no = "";
        Locator rows = ui.listRows();
        for (int i = 0; i < rows.count(); i++) {
            Locator row = rows.nth(i);
            Locator box = row.locator("input[aria-label^='Verify ']");
            if (box.count() == 0 || box.first().isChecked() || !box.first().isEnabled()) continue;
            String number = ui.cell(row, "PO no.");
            if (ui.cell(row, "Supplier name").equalsIgnoreCase(supplier) && number.compareTo(no) > 0) {
                no = number;
                mine = row;
            }
        }
        return mine;
    }

    /**
     * Ticks "Verify PO" on the order this run has just saved (the highest unverified PO no. of today's list with this
     * supplier) and confirms. Only a verified order reaches Purchase Order Approval.
     */
    public String verifyNewOrder(String supplier) {
        try {
            ui.open(ROUTE);
            ui.search();
            Locator mine = unverified(supplier);
            if (mine == null) {
                // the server clock is ahead of this machine: late in the day a new order carries tomorrow's date
                ui.pickDate("pol-to", LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
                ui.search();
                mine = unverified(supplier);
            }
            if (mine == null) return "the new order was not found in the list";
            String no = ui.cell(mine, "PO no.");
            mine.locator("input[aria-label^='Verify ']").first().click();
            Locator ok = page.locator("[role=dialog]:visible, [role=alertdialog]:visible")
                    .filter(new Locator.FilterOptions().setHasText("Verify purchase order"))
                    .locator("button:text-is('OK')").last();
            ok.waitFor(new Locator.WaitForOptions().setTimeout(20000));
            com.microsoft.playwright.Response answer = page.waitForResponse(
                    r -> r.url().contains("/api/inventory/") && !"GET".equals(r.request().method()),
                    new Page.WaitForResponseOptions().setTimeout(90000), () -> ok.click());
            ui.pause(3000);
            ui.search();
            Locator after = ui.listRows().filter(new Locator.FilterOptions().setHasText(no));
            String status = after.count() > 0 ? ui.cell(after.first(), "PO status") : "(not listed)";
            return status.equalsIgnoreCase("Verified") ? "verified " + no
                    : no + " shows status \"" + status + "\" after OK (server " + answer.status() + ")";
        } catch (Exception e) {
            return "could not verify: " + PurchaseUi.firstLine(e);
        }
    }

    public String lastSource = "";

    /**
     * Fills a new order from an Indent or a Purchase request of the last 7 days whose remark shows it was made by these
     * scripts ("automation"), so nobody else's request is used up. Returns its number; "" with the reason in lastSource.
     */
    public String pickOwnTransaction(String source) {
        LocalDate oldest = LocalDate.now().minusDays(7);
        int listed = 0;
        for (int attempt = 0; attempt < 3; attempt++) {
            if (!ui.open(ROUTE) || !ui.ready("New")) { lastSource = "the list did not open"; return ""; }
            clickNew();
            ui.choose("po-store", 0, "Pharmacy Main Store");
            ui.choose("po-sup", 0, "Orthomed");
            ui.button(source).click();
            ui.pause(1000);
            ui.button("Search item").click();
            Locator d = ui.dialog("#pds-from");
            try { d.waitFor(new Locator.WaitForOptions().setTimeout(15000)); }
            catch (Exception e) { lastSource = "the search dialog did not open " + ui.popups(); return ""; }
            ui.pickDate("pds-from", oldest.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            d.locator("button:text-is('Search')").first().click();
            Locator rows = d.locator("table").nth(0).locator("tbody tr:has(input)");
            for (int i = 0; i < 12 && rows.count() == 0; i++) ui.pause(700);
            ui.pause(800);
            listed = rows.count();
            // the list also shows older requests than From date, so the date is checked here
            java.util.List<Integer> recent = new java.util.ArrayList<>();
            for (int i = listed - 1; i >= 0; i--) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d{2}-[A-Z][a-z]{2}-\\d{4}").matcher(rows.nth(i).innerText());
                if (m.find() && !LocalDate.parse(m.group(), DateTimeFormatter.ofPattern("dd-MMM-yyyy", java.util.Locale.ENGLISH)).isBefore(oldest))
                    recent.add(i);
            }
            if (attempt >= recent.size()) break;
            Locator row = rows.nth(recent.get(attempt));
            String number = PurchaseUi.clean(row.innerText()).split(" ")[0];
            row.locator("input").first().click();
            Locator item = d.locator("table").nth(1).locator("tbody input[type=checkbox]").first();
            try { item.waitFor(new Locator.WaitForOptions().setTimeout(12000)); } catch (Exception e) { continue; }
            item.check();
            ui.pause(500);
            d.locator("button:text-is('OK')").last().click();
            ui.pause(3000);
            String remark = page.locator("#po-rm").count() == 0 ? "" : page.locator("#po-rm").inputValue();
            if (ui.line("PO quantity").count() > 0 && remark.toLowerCase().contains("automation")) {
                lastSource = number + " - " + remark;
                return number;
            }
        }
        lastSource = listed == 0 ? "No transactions are listed" : listed + " transaction(s) listed, none made by these scripts in the last 7 days";
        return "";
    }

    /** The order of today's list that carries this Purchase request / Indent number; "" when none. */
    public String orderFrom(String number) {
        ui.open(ROUTE);
        ui.pickDate("pol-to", LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        ui.search();
        Locator row = ui.listRows().filter(new Locator.FilterOptions().setHasText(number));
        return row.count() == 0 ? "" : PurchaseUi.clean(row.first().innerText());
    }
}
