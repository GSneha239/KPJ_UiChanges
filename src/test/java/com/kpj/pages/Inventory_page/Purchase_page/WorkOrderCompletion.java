package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Inventory &gt; Purchase &gt; Work Order Completion in the new nHIS UI: the list (dates, Store, Supplier, Print) and
 * New &gt; Store, Supplier, Work order, Invoice no., Invoice date &gt; Save.
 */
public class WorkOrderCompletion extends BasePage {

    private static final String ROUTE = "/inventory/work-order-completion";

    private final PurchaseUi ui;

    public WorkOrderCompletion(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public String lastSaveHttp = "", lastDiagnostics = "";

    private static String day(LocalDate d) { return d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); }

    private static Locator.FilterOptions text(String exactText) {
        return new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + exactText + "\\s*$"));
    }

    public String messages() {
        List<String> seen = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            ui.pause(500);
            for (String t : page.locator("app-toast-host .toast:visible, .p-toast-message:visible, [role=alertdialog]:visible").allInnerTexts()) {
                String s = PurchaseUi.clean(t);
                if (!s.isEmpty() && !seen.contains(s)) seen.add(s);
            }
        }
        return String.join(" | ", seen);
    }

    private void closeMessages() {
        Locator close = page.locator("app-toast-host .toast:visible button, .p-toast-message:visible button");
        for (int i = close.count() - 1; i >= 0; i--) {
            try { close.nth(i).click(new Locator.ClickOptions().setTimeout(2000)); } catch (Exception ignore) { }
        }
        ui.pause(500);
    }

    // ---- list --------------------------------------------------------------------------------------------------------

    public boolean navigateViaMenu() { return ui.open(ROUTE) && ui.ready("Search"); }

    public boolean onList() { return page.url().replaceFirst("\\?.*", "").endsWith(ROUTE); }

    /** The rows of the list; they carry no button or checkbox, only the class "click". */
    private Locator rows() { return page.locator("main table").first().locator("tbody tr.click"); }

    private Locator rowOf(String text) { return rows().filter(new Locator.FilterOptions().setHasText(text)).first(); }

    public void pickDates(LocalDate from, LocalDate to) {
        ui.pickDate("wc-from", day(from));
        ui.pickDate("wc-to", day(to));
    }

    /** Back to a later period: To first, so From is never after To. */
    public void pickDatesLater(LocalDate from, LocalDate to) {
        ui.pickDate("wc-to", day(to));
        ui.pickDate("wc-from", day(from));
    }

    public String filterStore(String name) { return ui.choose("wc-store", 0, name); }

    /** Picks a Store other than the one named; returns its name. */
    public String filterOtherStore(String name) {
        for (int i = 0; i < 3; i++) {
            String picked = ui.choose("wc-store", i);
            if (!picked.isEmpty() && !picked.equalsIgnoreCase(name)) return picked;
        }
        return "";
    }

    public String filterSupplier(String name) { return ui.choose("wc-sup", 0, name); }

    public int search() {
        try {
            page.waitForResponse(r -> r.url().contains("/api/inventory/work-order-completion/documents"),
                    new Page.WaitForResponseOptions().setTimeout(60000), () -> ui.button("Search").click());
        } catch (Exception e) {
            System.out.println("WorkOrderCompletion: Search got no answer - " + PurchaseUi.firstLine(e));
        }
        ui.pause(1500);
        return rows().count();
    }

    public boolean inList(String text) {
        return rows().filter(new Locator.FilterOptions().setHasText(text)).count() > 0;
    }

    public String rowText(String text) { return PurchaseUi.clean(rowOf(text).innerText()); }

    public String numberOf(String invoiceNo) { return ui.cell(rowOf(invoiceNo), "WOC no."); }

    /** Selects the completion and returns the item line shown below the list. */
    public String selectRow(String number) {
        for (int i = 0; i < 5; i++) {
            rowOf(number).locator("td").first().click();
            ui.pause(1800);
            if (String.valueOf(rowOf(number).getAttribute("class")).matches(".*\\bsel\\b.*")) break;
        }
        Locator details = page.locator("main table").nth(1).locator("tbody tr");
        return details.count() == 0 ? "" : PurchaseUi.clean(details.first().innerText());
    }

    public String printExpectingRefusal() {
        closeMessages();
        ui.button("Print").click();
        return messages();
    }

    public PdfReport.Result print() {
        closeMessages();
        int tabs = page.context().pages().size();
        ui.button("Print").click();
        return PdfReport.capture(page, tabs, 20000);
    }

    // ---- new completion ----------------------------------------------------------------------------------------------

    public boolean clickNew() {
        ui.dismissPrompt();
        page.locator("main a, main button").filter(text("New")).first().click();
        boolean ready = ui.ready("Save");
        ui.pause(1500);     // Store, Supplier and Work order load after the form
        return ready;
    }

    public boolean back() {
        page.locator("main a, main button").filter(text("Back")).first().click();
        try { page.waitForURL(u -> u.replaceFirst("\\?.*", "").endsWith(ROUTE), new Page.WaitForURLOptions().setTimeout(20000)); }
        catch (Exception ignore) { }
        return onList();
    }

    public String chooseStore(String name) { return ui.choose("wcn-store", 0, name); }

    public String chooseSupplier(String name) { return ui.choose("wcn-sup", 0, name); }

    /** Picks exactly this work order; "" when the dropdown does not offer it (never another order). */
    public String chooseWorkOrder(String number) {
        for (int attempt = 0; attempt < 3; attempt++) {
            page.locator("p-select:has(#wcn-wo), #wcn-wo").first().click();
            ui.pause(1500);
            if (ui.options().count() == 0) { page.keyboard().press("Escape"); ui.pause(700); continue; }
            Locator option = ui.options().filter(text(number));
            if (option.count() == 0) { page.keyboard().press("Escape"); ui.pause(700); return ""; }
            option.first().click();
            ui.pause(2500);
            return number;
        }
        return "";
    }

    private Locator lineRows() {
        return page.locator("main tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("button[aria-label^='Delete']")));
    }

    public int lines() { return lineRows().count(); }

    public String lineText() { return lines() == 0 ? "" : PurchaseUi.clean(lineRows().first().innerText()); }

    public void deleteLine() {
        lineRows().first().locator("button[aria-label^='Delete']").click();
        ui.pause(1000);
        Locator yes = ui.confirmYes();
        if (yes.count() > 0) yes.first().click();
        ui.pause(1000);
    }

    public String enterInvoiceNo(String value) { return ui.fill(page.locator("#wcn-inv"), value); }

    public String enterRemark(String value) { return ui.fill(page.locator("#wcn-rem"), value); }

    public String pickInvoiceDate(LocalDate d) { return ui.pickDate("wcn-invd", day(d)); }

    public String pickWorkOrderDate(LocalDate d) { return ui.pickDate("wcn-wod", day(d)); }

    public String saveExpectingRefusal() {
        closeMessages();
        ui.button("Save").click();
        return messages();
    }

    public String save() {
        closeMessages();
        String toast = ui.submit(ui.button("Save"));
        lastSaveHttp = ui.lastHttp;
        lastDiagnostics = ui.lastDiagnostics;
        return toast;
    }
}
