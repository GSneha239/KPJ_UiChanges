package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

/**
 * Inventory &gt; Purchase &gt; Goods Return Note (the old "Supplier Return Note") in the new nHIS UI: the list with its
 * Type / Status buttons, and New &gt; Supplier, Store &gt; Search item (GRN search dialog) &gt; Return qty &gt; Save.
 */
public class SupplierReturnNote extends BasePage {

    private static final String ROUTE = "/inventory/goods-return-note";

    private final PurchaseUi ui;

    public SupplierReturnNote(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public String lastSaveHttp = "", lastDiagnostics = "", lastTransaction = "", lastItem = "";
    public int lastAvailable = 0, lastSearchStatus = 0;

    private static String day(LocalDate d) { return d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); }

    private static Pattern exact(String text) { return Pattern.compile("^\\s*" + text + "\\s*$"); }

    // ---- list --------------------------------------------------------------------------------------------------------

    public boolean navigateViaMenu() { return ui.open(ROUTE) && ui.ready("Search"); }

    public void click(String button) { ui.button(button).click(); ui.pause(1200); }

    public String pickListDates(LocalDate from, LocalDate to) {
        return ui.pickDate("gr-from", day(from)) + " to " + ui.pickDate("gr-to", day(to));
    }

    public int listSearch() {
        lastSearchStatus = 0;
        lastSearchUrl = "";
        try {
            com.microsoft.playwright.Response answer = page.waitForResponse(r -> r.url().contains("/api/inventory/goods-return-note/documents"),
                    new Page.WaitForResponseOptions().setTimeout(60000), () -> ui.button("Search").click());
            lastSearchStatus = answer.status();
            lastSearchUrl = answer.url();
        } catch (Exception e) {
            System.out.println("SupplierReturnNote: Search got no answer - " + PurchaseUi.firstLine(e));
        }
        ui.pause(1500);
        return ui.listRows().count();
    }

    public String listRow(int index) { return PurchaseUi.clean(ui.listRows().nth(index).innerText()); }

    public void selectListRow(int index) { ui.listRows().nth(index).locator("td").nth(3).click(); ui.pause(2000); }

    public boolean enabled(String button) { return ui.button(button).isEnabled(); }

    public String toasts() {
        return PurchaseUi.clean(String.join(" | ", page.locator("app-toast-host .toast:visible").allInnerTexts()));
    }

    public String printFromList() {
        ui.button("Print").click();
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        for (int i = 0; i < 10; i++) {   // the message can come and go quickly
            ui.pause(400);
            for (String t : page.locator("app-toast-host .toast:visible, .p-toast-message:visible, [role=alertdialog]:visible").allInnerTexts()) {
                String s = PurchaseUi.clean(t);
                if (!s.isEmpty() && !s.contains("Reload page")) seen.add(s);
            }
        }
        return String.join(" | ", seen);
    }

    // ---- new return --------------------------------------------------------------------------------------------------

    public String lastSearchUrl = "";

    public String filterStore(String name) { return ui.choose("gr-store", 0, name); }

    public String filterSupplier(String name) { return ui.choose("gr-sup", 0, name); }

    public String filterGrnNo(String number) { return ui.fill(page.locator("#gr-no"), number); }

    public boolean back() {
        ui.pause(2000);   // a click while the new form is still loading is ignored
        page.locator("main a, main button").filter(new Locator.FilterOptions().setHasText(exact("Back"))).first().click();
        try { page.waitForURL(u -> u.replaceFirst("\\?.*", "").endsWith(ROUTE), new Page.WaitForURLOptions().setTimeout(20000)); }
        catch (Exception ignore) { }
        return page.url().replaceFirst("\\?.*", "").endsWith(ROUTE);
    }

    public boolean clickNew() {
        ui.dismissPrompt();
        page.locator("main a[href='" + ROUTE + "/new']").first().click();
        return ui.ready("Search item");
    }

    public boolean shows(String id) { return page.locator("#" + id).first().isVisible(); }

    public String chooseSupplier(String name) { return ui.choose("gre-sup", 0, name); }

    public String chooseStore(String name) { return ui.choose("gre-store", 0, name); }

    private Locator dialog() { return ui.dialog("#gis-from"); }

    public boolean openSearchItem() {
        ui.button("Search item").click();
        ui.pause(2000);
        return dialog().count() > 0;
    }

    public String pickSearchDates(LocalDate from, LocalDate to) {
        return ui.pickDate("gis-from", day(from)) + " to " + ui.pickDate("gis-to", day(to));
    }

    public void enterGrnNo(String no) { page.locator("#gis-no").fill(no); }

    private Locator transactions() { return dialog().locator("table:visible").nth(0).locator("tbody tr:has(input)"); }

    private Locator items() { return dialog().locator("table:visible").nth(1).locator("tbody tr:has(input)"); }

    private String cell(Locator row, String table, String head) {
        Locator heads = dialog().locator("table:visible").nth("items".equals(table) ? 1 : 0).locator("thead th");
        for (int i = 0; i < heads.count(); i++)
            if (PurchaseUi.clean(heads.nth(i).innerText()).equalsIgnoreCase(head)) return PurchaseUi.clean(row.locator("td").nth(i).innerText());
        return "";
    }

    public int searchInDialog() {
        dialog().locator("button:visible").filter(new Locator.FilterOptions().setHasText(exact("Search"))).first().click();
        for (long end = System.currentTimeMillis() + 30000; System.currentTimeMillis() < end; ) {
            ui.pause(1000);
            if (transactions().count() > 0) break;
        }
        return transactions().count();
    }

    private static int number(String s) {
        String t = s.replaceAll("[^0-9.]", "");
        return t.isEmpty() ? 0 : (int) Double.parseDouble(t);
    }

    /** Ticks the first transaction whose first item still has stock to return; returns "" if none has. */
    public String pickTransaction(int tryAtMost) {
        int n = Math.min(transactions().count(), tryAtMost);
        for (int i = 0; i < n; i++) {
            Locator box = transactions().nth(i).locator("input").first();
            box.click();
            ui.pause(2500);
            if (items().count() > 0) {
                lastAvailable = number(cell(items().first(), "items", "Avl for return"));
                if (lastAvailable >= 1) {
                    lastTransaction = cell(transactions().nth(i), "transactions", "Transaction no.");
                    lastItem = cell(items().first(), "items", "Item code") + " " + cell(items().first(), "items", "Item name");
                    return lastTransaction;
                }
            }
            if ("checkbox".equals(box.getAttribute("type")) && box.isChecked()) box.click();
        }
        return "";
    }

    /** Ticks the given transaction again (after a new search) and returns the first item's "Avl for return". */
    public int availableOf(String transaction) {
        for (int i = 0; i < transactions().count(); i++) {
            if (!cell(transactions().nth(i), "transactions", "Transaction no.").equals(transaction)) continue;
            transactions().nth(i).locator("input").first().click();
            ui.pause(2500);
            return items().count() > 0 ? number(cell(items().first(), "items", "Avl for return")) : 0;
        }
        return -1;
    }

    public boolean tickItem() {
        Locator box = items().first().locator("input[type=checkbox]");
        box.check();
        ui.pause(800);
        return box.isChecked();
    }

    public void closeDialog(String button) {
        dialog().locator("button:visible").filter(new Locator.FilterOptions().setHasText(exact(button))).first().click();
        ui.pause(1500);
    }

    public int formRows() { return ui.listRows().count(); }

    private Locator box(String label) { return page.locator("main tbody input[aria-label^='" + label + "']").first(); }

    public String enterReturnQty(String qty) {
        String entered = ui.fill(box("Return quantity"), qty);
        box("Return quantity").press("Tab");
        ui.pause(1000);
        return entered;
    }

    public String enterNetRate(String rate) {
        String wanted = rate.isEmpty() ? box("Net rate").inputValue() : rate;
        ui.fill(box("Net rate"), wanted);
        box("Net rate").press("Tab");
        ui.pause(1000);
        return box("Net rate").inputValue();
    }

    public String enterReason(String text) {
        ui.fill(box("Reason"), text);
        return ui.fill(page.locator("#gre-rm"), text);
    }

    public void removeFirstRow() {
        page.locator("main tbody button[aria-label^='Remove']").first().click();
        ui.pause(1000);
        Locator yes = ui.confirmYes();
        if (yes.count() > 0) yes.first().click();
        ui.pause(1000);
    }

    public void clearForm() {
        ui.button("Clear").click();
        ui.pause(1000);
        Locator yes = ui.confirmYes();
        if (yes.count() > 0) yes.first().click();
        ui.pause(1500);
    }

    public String save() {
        String toast = ui.submit(ui.button("Save"));
        lastSaveHttp = ui.lastHttp;
        lastDiagnostics = ui.lastDiagnostics;
        return toast;
    }

    public static boolean isSuccess(String toast) { return PurchaseUi.isSuccess(toast); }

    // ---- direct return: the item comes from the store's stock ---------------------------------------------------------

    private Locator stock() { return ui.dialog("#is-code"); }

    /** Picks a batch in the Item Search dialog and adds it; returns the batch line, or "" when none could be added. */
    public String addFromStock(String code, String batchStartsWith) {
        ui.button("Search item").click();
        ui.pause(2500);
        if (stock().count() == 0) return "";
        page.locator("#is-code").fill(code);
        stock().locator("button:visible").filter(new Locator.FilterOptions().setHasText(exact("Search"))).first().click();
        Locator item = stock().locator("table").nth(0).locator("tbody tr").filter(new Locator.FilterOptions().setHasText(code)).first();
        try { item.waitFor(new Locator.WaitForOptions().setTimeout(20000)); } catch (Exception e) { return ""; }
        ui.pause(1000);
        item.locator("td").nth(1).click();
        ui.pause(3000);
        acceptAlert();
        Locator batches = stock().locator("table").nth(1).locator("tbody tr:has(input)");
        if (batches.count() == 0) return "";
        Locator own = batches.filter(new Locator.FilterOptions().setHasText(batchStartsWith));
        Locator batch = own.count() > 0 ? own.first() : batches.first();
        String line = PurchaseUi.clean(batch.innerText());
        batch.locator("input").first().click();
        ui.pause(1200);
        acceptAlert();
        Locator chosen = stock().locator("table").nth(2).locator("tbody input[type=checkbox]").first();
        if (chosen.count() == 0) return "";
        chosen.check();                      // OK answers "Please Select Item" until this box is ticked as well
        ui.pause(600);
        stock().locator("button:visible").filter(new Locator.FilterOptions().setHasText(exact("OK"))).last().click();
        ui.pause(2000);
        return formRows() > 0 ? line : "";
    }

    /** "The Selling Price ... is lower than the Purchase Price" alert: only OK. */
    private void acceptAlert() {
        Locator ok = page.locator("[role=alertdialog]:visible").filter(new Locator.FilterOptions().setHasText("Alert"))
                .locator("button").filter(new Locator.FilterOptions().setHasText(exact("OK")));
        if (ok.count() > 0) { ok.first().click(); ui.pause(900); }
    }

    public String formCell(String head) { return formRows() == 0 ? "" : ui.cell(ui.listRows().first(), head); }

    public String closeOpenDialog() {
        Locator close = page.locator("[role=dialog]:visible button:text-is('Close')");
        if (close.count() > 0) { close.last().click(); ui.pause(1000); return "closed"; }
        return "";
    }
}
