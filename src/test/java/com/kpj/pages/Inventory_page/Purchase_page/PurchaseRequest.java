package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/**
 * Inventory &gt; Purchase &gt; Purchase Request in the new nHIS UI: list &gt; New &gt; Store &gt; Get items (search, tick, OK) &gt;
 * quantity, unit price, amount &gt; PR type, lead time, delivery place, remark &gt; Save.
 */
public class PurchaseRequest extends BasePage {

    private static final String ROUTE = "/inventory/purchase-request";

    private final PurchaseUi ui;

    public PurchaseRequest(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public String lastMenu = "", lastRoute = "", lastPickerSearch = "", lastPickerTick = "", lastPrDetails = "",
            lastPrType = "", lastLeadTime = "", lastDeliveryPlace = "", lastSaveDiagnostics = "", lastSaveHttp = "";
    private String lastNew = "", lastStore = "", lastPickerStore = "";
    private boolean pickerOk, detailsOk, leadOk;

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
            ui.button("Get items").waitFor(new Locator.WaitForOptions().setTimeout(20000));
            lastNew = "clicked New — the entry form is open";
        } catch (Exception e) {
            lastNew = "New did not open the entry form: " + PurchaseUi.firstLine(e);
        }
        return lastNew;
    }

    public boolean newClicked() { return lastNew.contains("form is open"); }

    public String selectStore() {
        lastStore = ui.choose("pr-store", 0, System.getProperty("store", "Pharmacy Main Store"));
        return lastStore.isEmpty() ? "(no Store could be selected)" : lastStore;
    }

    public boolean storeSelected() { return !lastStore.isEmpty(); }

    public String clickGetItems() { return ui.openPicker(); }

    public boolean itemPickerOpen() { return ui.pickerOpen(); }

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
        pickerOk = ui.pickerOk() && ui.line("PR quantity").count() > 0;
        return pickerOk ? "clicked \"OK\" — the item line is on the form" : "OK did not add the item " + ui.popups();
    }

    public boolean pickerOkClicked() { return pickerOk; }

    public String enterPrQuantityUnitPriceAmount(String qty, String unitPrice, String amount) {
        String q = ui.fill(ui.line("PR quantity"), qty);
        String p = ui.fill(ui.line("Unit price"), unitPrice);
        // Amount is calculated from quantity and price; it is typed only when the screen leaves it empty
        Locator box = ui.line("Amount");
        String a = box.count() == 0 ? "(no-field)" : box.inputValue();
        if (a.isEmpty() || a.matches("0(\\.0+)?")) a = box.count() > 0 && box.isEditable() ? ui.fill(box, amount) : a;
        detailsOk = !q.isEmpty() && !p.isEmpty() && !a.isEmpty() && !q.startsWith("(") && !p.startsWith("(") && !a.startsWith("(");
        lastPrDetails = "PR Quantity=[" + q + "], Unit Price=[" + p + "], Amount=[" + a + "]";
        return lastPrDetails;
    }

    public boolean prQuantityUnitPriceAmountEntered() { return detailsOk; }

    public String selectPrType() {
        lastPrType = ui.choose("pr-type", 0, System.getProperty("prType", "Inventory"));
        return lastPrType.isEmpty() ? "(no PR Type could be selected)" : lastPrType;
    }

    public boolean prTypeSelected() { return !lastPrType.isEmpty(); }

    public String enterDeliveryLeadTime(String leadTime) {
        String id = "pr-dl";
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

    public String selectDeliveryPlace() {
        lastDeliveryPlace = ui.choose("pr-dp", 0, System.getProperty("deliveryPlace", ""));
        return lastDeliveryPlace.isEmpty() ? "(no Delivery Place could be selected)" : lastDeliveryPlace;
    }

    public boolean deliveryPlaceSelected() { return !lastDeliveryPlace.isEmpty(); }

    public String enterRemarkAndRequester() {
        String text = "Stock replenishment - automation " + (System.currentTimeMillis() % 100000);
        String held = ui.fill(page.locator("#pr-rm"), text);
        if (held.startsWith("(")) return "(Remark / reason field not found)";
        String who = "";
        if (page.locator("#pr-rb").count() > 0) who = " | Requester By=" + ui.choose("pr-rb", 0);
        return "Remark/Reason=" + held + who;
    }

    public static boolean isSuccess(String toast) { return PurchaseUi.isSuccess(toast); }

    public String saveAndGetToast() {
        String toast = ui.submit(ui.button("Save"));
        lastSaveDiagnostics = ui.lastDiagnostics;
        lastSaveHttp = ui.lastHttp;
        return toast;
    }
}
