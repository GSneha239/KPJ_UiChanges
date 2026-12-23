package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/**
 * Inventory &gt; Purchase &gt; Approved Goods Return Note List (the old "Supplier Return Note Approval") in the new nHIS UI:
 * type and status buttons, list and item lines, Print, Modify and Approve. A Loan In is made first, so the test approves its own record.
 */
public class SupplierReturnNoteApproval extends BasePage {

    public static final String ROUTE = "/inventory/approved-goods-return-note";
    /** Loan types are listed by grn/documents, the others by approved-goods-return-note/documents. */
    public static final String LIST_API = "/documents?";
    private static final String LOAN_GRN = "/inventory/loan-grn";

    public final PurchaseUi ui;

    public SupplierReturnNoteApproval(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public boolean navigateViaMenu() { return ui.open(ROUTE) && ui.ready("Search"); }

    // ---- the test's own Loan In ----------------------------------------------------------------------------------------

    public boolean openNewLoanIn() {
        if (!ui.open(LOAN_GRN) || !ui.ready("New")) return false;
        ui.action("New").click();
        return ui.ready("Save");
    }

    public String fillLoanInHeader(String store, String supplier, String invoiceNo, String invoiceDate) {
        String s = ui.choose("le-store", 0, store);
        String v = ui.choose("le-sup", 0, supplier);
        String no = ui.fill(page.locator("#le-invn"), invoiceNo);
        String d = ui.pickDate("le-invd", invoiceDate);
        return s.isEmpty() || v.isEmpty() ? "" : s + ", " + v + ", invoice " + no + " of " + d;
    }

    /** Item, batch, expiry (this box has no calendar), quantity + Enter; returns the added line or "". */
    public String addLoanInItem(String item, String wanted, String batch, String expiry, String qty) {
        if (ui.pickSuggestion("#le-name", item, wanted).isEmpty()) return "";
        ui.fill(page.locator("#le-batch"), batch);
        ui.fill(page.locator("#le-exp"), expiry);
        if (ui.value("#le-wac").isEmpty()) ui.fill(page.locator("#le-wac"), "1");
        Locator q = page.locator("#le-qty");
        q.fill(qty);
        q.press("Enter");
        ui.pause(2500);
        return ui.listRows().count() == 0 ? "" : PurchaseUi.clean(ui.listRows().first().innerText());
    }

    public String saveLoanIn() { return ui.act(ui.button("Save"), 40000); }

    // ---- list -----------------------------------------------------------------------------------------------------------

    public int search() { return ui.searchList(LIST_API); }

    public Locator row(String number) { return ui.listRows().filter(new Locator.FilterOptions().setHasText(number)).first(); }

    public boolean listed(String number) { return ui.listRows().filter(new Locator.FilterOptions().setHasText(number)).count() > 0; }

    /** Clicks the row; returns the lines shown below the list. */
    public String openLines(String number) {
        row(number).locator("td").nth(1).click();
        ui.pause(2500);
        return PurchaseUi.clean(page.locator("main table").nth(1).locator("tbody").innerText());
    }

    public Locator rowControl(String number, String label) {
        return row(number).locator("[aria-label^='" + label + "'], button:text-is('" + label + "')").first();
    }

    public boolean openModify(String number) {
        rowControl(number, "Modify").click();
        return ui.ready("Modify") && page.url().contains("/edit");
    }

    public String changeQuantity(String qty) {
        ui.fill(ui.line("Quantity"), qty);
        ui.pause(800);
        return ui.line("Quantity").inputValue();
    }

    public String saveModify() { return ui.act(ui.button("Modify"), 40000); }

    public String approve(String number) { return ui.act(rowControl(number, "Approve"), 40000); }
}
