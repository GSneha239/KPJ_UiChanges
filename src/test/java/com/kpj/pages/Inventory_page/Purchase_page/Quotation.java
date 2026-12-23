package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Inventory &gt; Purchase &gt; Quotation in the new nHIS UI: list &gt; New &gt; Supplier, Store &gt; "New item" line and a
 * "Get items" line, each with its details and Add term &amp; condition &gt; Save.
 */
public class Quotation extends BasePage {

    private static final String ROUTE = "/inventory/quotation";

    private final PurchaseUi ui;

    public Quotation(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public String lastMenu = "", lastRoute = "", lastSupplier = "", lastItemName = "", lastQuotationDetails = "",
            lastPaymentTerms = "", lastTermsCondition = "", lastSaveDiagnostics = "";
    private String lastNew = "", lastStore = "", lastPickerStore = "", lastTick = "", lastTermsAdd = "", lastTermsOk = "";
    private boolean newItemHandled, pickerOk, detailsOk;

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

    public String selectSupplier() {
        lastSupplier = ui.choose("qn-sup", 0, System.getProperty("supplier", ""));
        return lastSupplier.isEmpty() ? "(no supplier could be selected)" : lastSupplier;
    }

    public boolean supplierSelected() { return !lastSupplier.isEmpty(); }

    public String selectStore() {
        lastStore = ui.choose("qn-store", 0, System.getProperty("store", "Pharmacy Main Store"));
        return lastStore.isEmpty() ? "(no Store could be selected)" : lastStore;
    }

    public boolean storeSelected() { return !lastStore.isEmpty(); }

    /** Item name for the search dialog; kept until the dialog is open. */
    public String enterItemName(String name) {
        lastItemName = name;
        return ui.pickerOpen() ? ui.enterItemName(name) : "Item name \"" + name + "\" (entered when the item search opens)";
    }

    public boolean itemNameEntered() { return !lastItemName.isEmpty(); }

    public String clickNewItemTab() { return "no separate New Item tab"; }

    private Locator lines() {
        return page.locator("main tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[aria-label^='Quantity']")));
    }

    public String clickNewItemButton() {
        int before = lines().count();
        try {
            ui.button("New item").click();
            for (int i = 0; i < 20 && lines().count() <= before; i++) ui.pause(500);
        } catch (Exception e) {
            return "New item could not be clicked: " + PurchaseUi.firstLine(e);
        }
        newItemHandled = lines().count() > before;
        return newItemHandled ? "clicked \"New item\" — an editable item line was added" : "no line was added " + ui.popups();
    }

    public boolean newItemButtonHandled() { return newItemHandled; }

    public boolean quotationDetailsOpen() { return lines().count() > 0; }

    private String put(Locator row, String field, String value, List<String> got) {
        Locator box = row.locator("input[aria-label^='" + field + "'], textarea[aria-label^='" + field + "']").first();
        if (box.count() == 0) { got.add(field + "=(no-field)"); return "(no-field)"; }
        // blank means "leave what the line already has"; a locked box keeps the item master's value
        String held = value.isEmpty() || !box.isEditable() ? box.inputValue() : ui.fill(box, value);
        got.add(field + "=[" + held + "]");
        return held;
    }

    /** Fills the newest item line. */
    public String enterQuotationDetails(String itemCode, String itemName, String qty, String costPrice, String excise, String taxPercent) {
        List<String> got = new ArrayList<>();
        Locator row = lines().last();
        put(row, "Item code", itemCode, got);
        put(row, "Item name", itemName, got);
        String q = put(row, "Quantity", qty, got);
        String c = put(row, "Cost price", costPrice, got);
        put(row, "Excise %", excise, got);
        put(row, "Tax %", taxPercent, got);
        detailsOk = !q.equals("(no-field)") && !q.isEmpty() && !c.equals("(no-field)") && !c.isEmpty();
        lastQuotationDetails = String.join(", ", got);
        return lastQuotationDetails;
    }

    public boolean quotationDetailsEntered() { return detailsOk; }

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

    public String clickGetItems() { return ui.openPicker(); }

    public boolean itemPickerOpen() { return ui.pickerOpen(); }

    public String selectPickerStore() {
        lastPickerStore = ui.pickerStore(lastStore);
        return lastPickerStore.isEmpty() ? "(no Store in the dialog)" : lastPickerStore;
    }

    public boolean pickerStoreSelected() { return !lastPickerStore.isEmpty(); }

    public String clickSearchInPicker() {
        if (!lastItemName.isEmpty()) ui.enterItemName(lastItemName);
        return ui.pickerSearch();
    }

    public int pickerRowCount() { return ui.pickerRowCount(); }

    public String tickFirstItemInPicker() {
        lastTick = ui.tickFirstItem();
        return lastTick.isEmpty() ? "(the item could not be ticked)" : lastTick;
    }

    public boolean pickerItemTicked() { return !lastTick.isEmpty() && ui.firstItemTicked(); }

    public String clickOkInPicker() {
        int before = lines().count();
        pickerOk = ui.pickerOk();
        for (int i = 0; i < 10 && lines().count() <= before; i++) ui.pause(500);
        pickerOk = pickerOk && lines().count() > before;
        return pickerOk ? "clicked \"OK\" — the item line is on the form" : "OK did not add the item " + ui.popups();
    }

    public boolean pickerOkClicked() { return pickerOk; }

    public static boolean isSuccess(String toast) { return PurchaseUi.isSuccess(toast); }

    public String saveAndGetToast() {
        String toast = ui.submit(ui.button("Save"));
        lastSaveDiagnostics = ui.lastDiagnostics;
        return toast;
    }
}
