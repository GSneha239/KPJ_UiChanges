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
 * Inventory &gt; Purchase &gt; Expired Item Return in the new nHIS UI: the list (dates, Store, Supplier, Search, Print,
 * Export, Credit note) and New &gt; Supplier, Store &gt; Get items (expired stock dialog) &gt; Return qty &gt; Save.
 */
public class ExpiredItemReturn extends BasePage {

    private static final String ROUTE = "/inventory/expired-item-return";

    private final PurchaseUi ui;

    public ExpiredItemReturn(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public String lastSaveHttp = "", lastDiagnostics = "", lastMessage = "";
    public int lastSearchStatus = 0;

    private static String day(LocalDate d) { return d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); }

    private static Pattern exact(String text) { return Pattern.compile("^\\s*" + text + "\\s*$"); }

    /** Every message on screen during the next few seconds. */
    public String messages() {
        List<String> seen = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            ui.pause(500);
            for (String t : page.locator("app-toast-host .toast:visible, .p-toast-message:visible, [role=alertdialog]:visible").allInnerTexts()) {
                String s = PurchaseUi.clean(t);
                if (!s.isEmpty() && !seen.contains(s)) seen.add(s);
            }
        }
        lastMessage = String.join(" | ", seen);
        return lastMessage;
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

    public String pickFrom(LocalDate d) { return ui.pickDate("eir-from", day(d)); }

    public String pickTo(LocalDate d) { return ui.pickDate("eir-to", day(d)); }

    /** True when the To calendar does not let a day before the From date be picked. */
    public boolean toRefusesEarlierThanFrom() {
        String from = page.locator("#eir-from").inputValue();
        LocalDate earlier = LocalDate.parse(from, DateTimeFormatter.ofPattern("dd/MM/yyyy")).minusDays(1);
        ui.pickDate("eir-to", day(earlier));
        page.keyboard().press("Escape");
        ui.pause(600);
        LocalDate to = LocalDate.parse(page.locator("#eir-to").inputValue(), DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        return !to.isBefore(LocalDate.parse(from, DateTimeFormatter.ofPattern("dd/MM/yyyy")));
    }

    public String chooseListStore(String name) { return ui.choose("eir-store", 0, name); }

    public String chooseListSupplier(String name) { return ui.choose("eir-sup", 0, name); }

    public int search() {
        closeMessages();
        lastSearchStatus = 0;
        try {
            lastSearchStatus = page.waitForResponse(r -> r.url().contains("/api/inventory/expired-item-return/documents") && !r.url().contains("/lines"),
                    new Page.WaitForResponseOptions().setTimeout(60000), () -> ui.button("Search").click()).status();
        } catch (Exception e) {
            System.out.println("ExpiredItemReturn: Search got no answer - " + PurchaseUi.firstLine(e));
        }
        ui.pause(1500);
        return ui.listRows().count();
    }

    public List<String> column(String head) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < ui.listRows().count(); i++) out.add(ui.cell(ui.listRows().nth(i), head));
        return out;
    }

    private Locator rowOf(String returnNo) { return ui.listRows().filter(new Locator.FilterOptions().setHasText(returnNo)).first(); }

    public String rowText(String returnNo) { return PurchaseUi.clean(rowOf(returnNo).innerText()); }

    /** Clicks the row and returns the first line of the details table. */
    public String selectRow(String returnNo) {
        rowOf(returnNo).locator("td").nth(2).click();
        ui.pause(2500);
        Locator details = page.locator("main table").nth(1).locator("tbody tr");
        return details.count() == 0 ? "" : PurchaseUi.clean(details.first().innerText());
    }

    public int filter(String text) {
        page.locator("main input[placeholder='Filter the list']").first().fill(text);
        ui.pause(1200);
        return ui.listRows().count();
    }

    public boolean enabled(String button) { return ui.button(button).isEnabled(); }

    public String export() {
        try {
            return page.waitForDownload(new Page.WaitForDownloadOptions().setTimeout(20000), () -> ui.button("Export").click())
                    .suggestedFilename();
        } catch (Exception e) {
            return "";
        }
    }

    public String printWithoutSelection() {
        closeMessages();
        ui.button("Print").click();
        return messages();
    }

    public PdfReport.Result printSelected() {
        closeMessages();
        int tabs = page.context().pages().size();
        ui.button("Print").click();
        return PdfReport.capture(page, tabs, 20000);
    }

    /** Opens the row's Credit note dialog, ticks Authenticate, Saves and returns the screen's message. */
    public String saveCreditNote(String returnNo) {
        closeMessages();
        rowOf(returnNo).locator("button[aria-label^='Credit note']").first().click();
        ui.pause(2000);
        Locator dialog = ui.dialog("#eir-cnno");
        if (dialog.count() == 0) return "";
        dialog.locator("input[type=checkbox]").first().check();
        ui.pause(600);
        return ui.submit(dialog.locator("button:visible").filter(new Locator.FilterOptions().setHasText(exact("Save"))).first());
    }

    // ---- new return --------------------------------------------------------------------------------------------------

    public boolean clickNew() {
        ui.dismissPrompt();
        page.locator("main a[href='" + ROUTE + "/new']").first().click();
        return ui.ready("Get items");
    }

    public void back() {
        page.locator("main a, main button").filter(new Locator.FilterOptions().setHasText(exact("Back"))).first().click();
        ui.pause(2500);
    }

    public boolean onList() { return page.url().replaceFirst("\\?.*", "").endsWith(ROUTE); }

    public String getItemsWithoutSupplier() {
        closeMessages();
        ui.button("Get items").click();
        return messages();
    }

    public String saveWithoutItems() {
        closeMessages();
        ui.button("Save").click();
        return messages();
    }

    public void click(String button) { ui.button(button).click(); ui.pause(800); }

    public String chooseSupplier(String name) { return ui.choose("ein-sup", 0, name); }

    public String chooseStore(String name) { return ui.choose("ein-store", 0, name); }

    private Locator itemDialog() { return ui.dialog("#es-from"); }

    public boolean openGetItems() {
        ui.button("Get items").click();
        ui.pause(2000);
        return itemDialog().count() > 0;
    }

    private Locator stockRows() { return itemDialog().locator("tbody tr:has(input[type=checkbox])"); }

    public int searchExpiredStock(LocalDate from) {
        ui.pickDate("es-from", day(from));
        itemDialog().locator("button:visible").filter(new Locator.FilterOptions().setHasText(exact("Search"))).first().click();
        for (long end = System.currentTimeMillis() + 40000; System.currentTimeMillis() < end; ) {
            ui.pause(1000);
            if (stockRows().count() > 0) break;
        }
        return stockRows().count();
    }

    /** Ticks the first expired batch that still has stock, presses OK and returns the row's text. */
    public String addFirstBatchWithStock() {
        Locator heads = itemDialog().locator("thead th");
        int stock = -1;
        for (int i = 0; i < heads.count(); i++)
            if (PurchaseUi.clean(heads.nth(i).innerText()).equalsIgnoreCase("Available stock")) stock = i;
        for (int i = 0; i < stockRows().count() && stock >= 0; i++) {
            String available = stockRows().nth(i).locator("td").nth(stock).innerText().replaceAll("[^0-9.]", "");
            if (available.isEmpty() || Double.parseDouble(available) < 1) continue;
            String text = PurchaseUi.clean(stockRows().nth(i).innerText());
            stockRows().nth(i).locator("input[type=checkbox]").first().check();
            ui.pause(600);
            itemDialog().locator("button:visible").filter(new Locator.FilterOptions().setHasText(exact("OK"))).first().click();
            ui.pause(2000);
            return text;
        }
        return "";
    }

    public int formRows() { return ui.listRows().count(); }

    private Locator box(String label) { return page.locator("main tbody input[aria-label^='" + label + "']").first(); }

    public void deleteFirstRow() {
        page.locator("main tbody button[aria-label^='Delete']").first().click();
        ui.pause(1000);
        Locator yes = ui.confirmYes();
        if (yes.count() > 0) yes.first().click();
        ui.pause(1000);
    }

    public String enter(String label, String value) {
        String entered = ui.fill(box(label), value);
        box(label).press("Tab");
        ui.pause(1000);
        return entered;
    }

    public String enterRemark(String text) { return ui.fill(page.locator("#ein-rem"), text); }

    public String applyDiscount(String percent) {
        ui.fill(page.locator("#ein-cd"), percent);
        ui.button("Apply Dis %").click();
        ui.pause(1500);
        return box("Discount percent").inputValue();
    }

    public String netAmount() { return ui.cell(ui.listRows().first(), "Net amount"); }

    public String save() {
        closeMessages();
        String toast = ui.submit(ui.button("Save"));
        lastSaveHttp = ui.lastHttp;
        lastDiagnostics = ui.lastDiagnostics;
        return toast;
    }

    public static boolean isSuccess(String toast) { return PurchaseUi.isSuccess(toast); }
}
