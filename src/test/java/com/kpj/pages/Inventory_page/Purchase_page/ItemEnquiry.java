package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Page;

/**
 * Inventory &gt; Purchase &gt; Item Enquiry in the new nHIS UI: list &gt; New &gt; Store &gt; Get items (search, tick, OK) &gt;
 * Supplier &gt; Add term &amp; condition &gt; Header, quantity, remarks &gt; Save.
 */
public class ItemEnquiry extends BasePage {

    private static final String ROUTE = "/inventory/item-enquiry";

    private final PurchaseUi ui;

    public ItemEnquiry(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public String lastMenu = "", lastRoute = "", lastNew = "", lastGetItems = "", lastTick = "", lastOk = "",
            lastSupplier = "", lastPaymentTerms = "", lastTermsCondition = "", lastQtyRemarks = "", lastSaveDiagnostics = "";
    public String lastStore = "", lastPickerStore = "";
    private String lastItemName = "", lastTermsAdd = "", lastTermsOk = "";
    private boolean qtyOk;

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
            ui.button("Get items").waitFor(new com.microsoft.playwright.Locator.WaitForOptions().setTimeout(20000));
            lastNew = "clicked New — the entry form is open";
        } catch (Exception e) {
            lastNew = "New did not open the entry form: " + PurchaseUi.firstLine(e);
        }
        return lastNew;
    }

    public boolean newClicked() { return lastNew.contains("form is open"); }

    public String selectStore() {
        String s = ui.choose("ien-store", 0, System.getProperty("store", "Pharmacy Main Store"));
        lastStore = s.isEmpty() ? "" : s;
        return s.isEmpty() ? "(no Store could be selected)" : s;
    }

    public boolean storeSelected() { return !lastStore.isEmpty(); }

    public String clickGetItems() { lastGetItems = ui.openPicker(); return lastGetItems; }

    public boolean itemPickerOpen() { return ui.pickerOpen(); }

    public String selectPickerStore() {
        lastPickerStore = ui.pickerStore(lastStore);
        return lastPickerStore.isEmpty() ? "(no Store in the dialog)" : lastPickerStore;
    }

    public boolean pickerStoreSelected() { return !lastPickerStore.isEmpty(); }

    public String enterItemName(String name) { lastItemName = name; return ui.enterItemName(name); }

    public boolean itemNameEntered() {
        return page.locator("#pis-name").count() > 0 && page.locator("#pis-name").inputValue().equals(lastItemName);
    }

    public String clickSearch() { return ui.pickerSearch(); }

    public int rowCount() { return ui.pickerRowCount(); }

    public String describeRows() { return ui.describeRows(); }

    public String tickFirstItem() {
        lastTick = ui.tickFirstItem();
        return lastTick.isEmpty() ? "(the item could not be ticked)" : lastTick;
    }

    public boolean itemTicked() { return !lastTick.isEmpty() && ui.firstItemTicked(); }

    public String clickOk() {
        lastOk = ui.pickerOk() && ui.line("Quantity").count() > 0 ? "clicked \"OK\" — the item line is on the form"
                : "OK did not add the item " + ui.popups();
        return lastOk;
    }

    public boolean okClicked() { return lastOk.startsWith("clicked \""); }

    public String selectSupplier() {
        lastSupplier = ui.chooseMulti("ien-sup", 0, System.getProperty("supplier", ""));
        return lastSupplier.isEmpty() ? "(no supplier could be selected)" : lastSupplier;
    }

    public boolean supplierSelected() { return !lastSupplier.isEmpty(); }

    /** In the new screen the tick is the checkbox inside the Supplier list: confirm the ticked supplier is shown. */
    public String tickSupplierCheckbox() {
        String shown = ui.chosen("ien-sup");
        return supplierTicked() ? "ticked in the Supplier list; the field shows \"" + shown + "\"" : "the field shows \"" + shown + "\"";
    }

    public boolean supplierTicked() { return !lastSupplier.isEmpty() && ui.chosen("ien-sup").contains(lastSupplier); }

    public String clickAddTermsAndCondition() { return ui.openTerms("Add term & condition"); }

    public boolean termsDialogOpen() { return ui.termsOpen(); }

    public String selectPaymentTerms() {
        lastPaymentTerms = ui.choose("ptc-pay", 0);
        return lastPaymentTerms.isEmpty() ? "(no Payment Terms could be selected)" : lastPaymentTerms;
    }

    public boolean paymentTermsSelected() { return !lastPaymentTerms.isEmpty(); }

    public String selectTermsCondition() {
        lastTermsCondition = ui.chooseTerm();
        return lastTermsCondition.isEmpty() ? "(no Terms and Condition could be selected)" : lastTermsCondition;
    }

    public boolean termsConditionSelected() { return !lastTermsCondition.isEmpty(); }

    public String clickAddInTermsDialog() { lastTermsAdd = ui.addTerm(lastTermsCondition); return lastTermsAdd; }

    public boolean termsAdded() { return lastTermsAdd.startsWith("clicked \""); }

    public String clickOkTermsDialog() { lastTermsOk = ui.okTerms(); return lastTermsOk; }

    public boolean termsOkClicked() { return lastTermsOk.startsWith("clicked \""); }

    /** Line quantity and remarks, plus the mandatory Header of the new screen. */
    public String enterQuantityAndRemarks(String qty, String remarks) {
        String header = ui.fill(page.locator("#ien-hdr"), remarks);
        String q = ui.fill(ui.line("Quantity"), qty);
        String r = ui.fill(ui.line("Remarks"), remarks);
        qtyOk = !header.equals("(no-field)") && q.replaceFirst("^0+", "").equals(qty) && !r.equals("(no-field)");
        lastQtyRemarks = "Header=[" + header + "], Quantity=[" + q + "], Remarks=[" + r + "]";
        return lastQtyRemarks;
    }

    public boolean quantityAndRemarksEntered() { return qtyOk; }

    public static boolean isSuccess(String toast) { return PurchaseUi.isSuccess(toast); }

    public String saveAndGetToast() {
        String toast = ui.submit(ui.button("Save"));
        lastSaveDiagnostics = ui.lastDiagnostics;
        return toast;
    }
}
