package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Inventory &gt; Purchase &gt; Loan Goods Return Note (the old "Loan Supplier Return Note") in the new nHIS UI.
 * Loan Out is saved here from store stock; Return Loan Out opens the Loan GRN form with its own "Loan Out search".
 */
public class LoanSupplierReturnNote extends BasePage {

    public static final String ROUTE = "/inventory/loan-goods-return-note";
    public static final String LIST_API = "/api/inventory/loan-goods-return-note/documents";

    public final PurchaseUi ui;

    public LoanSupplierReturnNote(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public boolean navigateViaMenu() { return ui.open(ROUTE) && ui.ready("Search"); }

    public boolean clickNew() {
        ui.dismissPrompt();
        ui.action("New").click();
        return ui.ready("Search item");
    }

    public String chooseSupplier(String name) { return ui.choose("lre-sup", 0, name); }

    public String chooseStore(String name) { return ui.choose("lre-store", 0, name); }

    /** Adds a stock batch through the Item Search dialog (the same dialog as the Goods Return Note's Direct return). */
    public String addFromStock(String code, String batch) { return new SupplierReturnNote(page).addFromStock(code, batch); }

    public int formRows() { return ui.listRows().count(); }

    public String formCell(String head) { return formRows() == 0 ? "" : ui.cell(ui.listRows().first(), head); }

    public String enterReturnQty(String qty) {
        String now = ui.fill(ui.line("Return quantity"), qty);
        ui.pause(700);
        return now.equals("(no-field)") ? now : ui.line("Return quantity").inputValue();
    }

    public String enterReason(String text) {
        ui.fill(ui.line("Reason"), text);
        return ui.fill(page.locator("#lre-rm"), text);
    }

    public void removeLine() {
        ui.listRows().first().locator("button").last().click();
        ui.pause(1000);
        Locator yes = ui.confirmYes();
        if (yes.count() > 0) { yes.click(); ui.pause(800); }
    }

    public void clearForm() {
        ui.button("Clear").click();
        ui.pause(1000);
        Locator yes = ui.confirmYes();
        if (yes.count() > 0) yes.click();
        ui.pause(1500);
    }

    public String save() { return ui.act(ui.button("Save"), 40000); }

    /** LO2600000125 in "SRN Added Successfully LO2600000125". */
    public static String number(String toast) {
        Matcher m = Pattern.compile("\\b([A-Z]{2,4}\\d{8,})\\b").matcher(toast);
        return m.find() ? m.group(1) : "";
    }

    public Locator row(String number) { return ui.listRows().filter(new Locator.FilterOptions().setHasText(number)).first(); }

    public boolean listed(String number) { return ui.listRows().filter(new Locator.FilterOptions().setHasText(number)).count() > 0; }

    // ---- Return Loan Out ---------------------------------------------------------------------------------------------

    public Locator loanOutSearch() { return ui.dialog("#ls-no"); }

    /** New &gt; Return Loan Out: opens the Loan GRN form; true when its Search item button is there. */
    public boolean openReturnLoanOut() {
        ui.action("Return Loan Out").click();
        ui.pause(2500);
        return page.url().contains("/inventory/loan-grn/new") && ui.ready("Search item");
    }

    public boolean openLoanOutSearch(String supplier, String store) {
        ui.choose("le-store", 0, store);
        ui.choose("le-sup", 0, supplier);
        ui.button("Search item").click();
        ui.pause(2500);
        return loanOutSearch().count() > 0;
    }

    private Locator loanOuts() { return loanOutSearch().locator("table").first().locator("tbody tr:has(input)"); }

    public int searchLoanOut() {
        loanOutSearch().locator("button:text-is('Search')").first().click();
        for (int i = 0; i < 30 && loanOuts().count() == 0; i++) ui.pause(700);
        ui.pause(700);
        return loanOuts().count();
    }

    /** Ticks a Loan Out; returns its first item's text, or "" when no item is listed for it. "(not found)" when it is not offered. */
    public String tickLoanOut(String number) {
        Locator row = loanOuts().filter(new Locator.FilterOptions().setHasText(number));
        if (row.count() == 0) return "(not found)";
        row.first().locator("input").first().check();
        Locator items = loanOutSearch().locator("table").nth(1).locator("tbody tr:has(input)");
        for (int i = 0; i < 12 && items.count() == 0; i++) ui.pause(700);
        return items.count() == 0 ? "" : PurchaseUi.clean(items.first().innerText());
    }

    public int acceptLoanOut() {
        Locator box = loanOutSearch().locator("table").nth(1).locator("tbody input[type=checkbox]").first();
        if (!box.isChecked()) box.check();
        loanOutSearch().locator("button:text-is('OK')").last().click();
        ui.pause(2000);
        return formRows();
    }

    public void closeLoanOutSearch() {
        if (loanOutSearch().count() > 0) { loanOutSearch().locator("button:text-is('Close')").last().click(); ui.pause(900); }
    }
}
