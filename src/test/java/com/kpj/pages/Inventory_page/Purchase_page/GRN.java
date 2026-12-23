package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Inventory &gt; Purchase &gt; GRN in the new nHIS UI: the list (Search, Export, Update GRN, Print, Approve) and New &gt;
 * Store, Supplier, invoice, PR type &gt; item search &gt; quantity, batch, expiry, FOC &gt; Save.
 */
public class GRN extends BasePage {

    private static final String ROUTE = "/inventory/grn";

    private final PurchaseUi ui;

    public GRN(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public String lastSaveHttp = "", lastGrnNo = "", lastMessage = "";
    /** The body of the last Save request. */
    public String lastSent = "";

    private static String day(LocalDate d) { return d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); }

    private static Locator.FilterOptions text(String exact) {
        return new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + exact + "\\s*$"));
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

    // ---- new GRN -----------------------------------------------------------------------------------------------------

    public boolean navigateViaMenu() { return ui.open(ROUTE) && ui.ready("Search"); }

    public boolean clickNew() {
        ui.dismissPrompt();
        page.locator("main a, main button").filter(text("New")).first().click();
        return ui.ready("Save");
    }

    public void click(String button) { ui.button(button).click(); ui.pause(1200); }

    public boolean shows(String id) { return page.locator("#" + id).first().isVisible(); }

    public String chooseStore(String name) { return ui.choose("ge-store", 0, name); }

    public String chooseSupplier(String name) { return ui.choose("ge-sup", 0, name); }

    public String choosePrType(String name) { return ui.choose("ge-pr", 0, name); }

    public String enterInvoiceNo(String no) { return ui.fill(page.locator("#ge-inv"), no); }

    public String pickInvoiceDate(LocalDate d) { return ui.pickDate("ge-invd", day(d)); }

    public String searchAndPickItem(String name) {
        Locator box = page.locator("#ge-name");
        box.click();
        box.fill("");
        box.pressSequentially(name, new Locator.PressSequentiallyOptions().setDelay(90));
        try { ui.options().first().waitFor(new Locator.WaitForOptions().setTimeout(20000)); }
        catch (Exception e) { return ""; }
        ui.pause(2500);         // the first list can still be the one for the first letters only
        String picked = PurchaseUi.clean(ui.options().first().innerText());
        ui.options().first().click();
        ui.pause(2000);
        return picked;
    }

    public String itemCode() { return page.locator("#ge-code").inputValue(); }

    /** Types the quantity, presses Enter and returns the id of the box that then has the cursor. */
    public String enterQuantityAndEnter(String quantity) {
        ui.fill(page.locator("#ge-qty"), quantity);
        page.locator("#ge-qty").press("Enter");
        ui.pause(800);
        return String.valueOf(page.evaluate("() => document.activeElement.id"));
    }

    public String enterBatch(String batch) { return ui.fill(page.locator("#ge-batch"), batch); }

    /** The Expiry date box has no calendar, so it is typed (allowed for this box only). */
    public String enterExpiry(LocalDate d) {
        Locator box = page.locator("#ge-exp");
        box.fill(day(d));
        box.press("Tab");
        ui.pause(800);
        return box.inputValue();
    }

    public int enterFocAndEnter(String foc) {
        ui.fill(page.locator("#ge-foc"), foc);
        page.locator("#ge-foc").press("Enter");
        ui.pause(2000);
        return lines();
    }

    public int lines() { return ui.listRows().count(); }

    public String lineText() { return lines() == 0 ? "" : PurchaseUi.clean(ui.listRows().first().innerText()); }

    public int copyBatch() {
        ui.listRows().first().locator("td").nth(1).locator("button").first().click();
        ui.pause(2000);
        return lines();
    }

    public int deleteLastLine() {
        page.locator("main tbody button[aria-label^='Delete']").last().click();
        ui.pause(1000);
        Locator yes = ui.confirmYes();
        if (yes.count() > 0) yes.first().click();
        ui.pause(1000);
        return lines();
    }

    public boolean tickLineCheckbox() {
        Locator box = ui.listRows().first().locator("input[type=checkbox]").first();
        box.check();
        ui.pause(800);
        return box.isChecked();
    }

    private Locator dialog() { return page.locator("[role=dialog]:visible").last(); }

    public String openDialog(String button) {
        ui.button(button).click();
        ui.pause(2500);
        return page.locator("[role=dialog]:visible").count() == 0 ? "" : PurchaseUi.clean(dialog().innerText());
    }

    public void pressInDialog(String button) {
        dialog().locator("button:visible").filter(text(button)).first().click();
        ui.pause(2000);
    }

    public String dialogText() {
        return page.locator("[role=dialog]:visible").count() == 0 ? "" : PurchaseUi.clean(dialog().innerText());
    }

    /** Clicks Save; returns the server's reply to it and records the GRN number. */
    public String save() {
        closeMessages();
        lastSaveHttp = "";
        lastSent = "";
        lastGrnNo = "";
        try {
            Response r = page.waitForResponse(x -> x.url().contains("/api/inventory/grn/save"),
                    new Page.WaitForResponseOptions().setTimeout(90000), () -> ui.button("Save").click());
            lastSent = String.valueOf(r.request().postData());
            lastSaveHttp = r.status() + " " + PurchaseUi.clean(r.text());
        } catch (Exception e) {
            lastSaveHttp = "Save sent no request (" + PurchaseUi.firstLine(e) + ")";
        }
        Matcher m = Pattern.compile("\"transNo\"\\s*:\\s*\"([^\"]+)\"").matcher(lastSaveHttp);
        if (m.find()) lastGrnNo = m.group(1);
        return lastSaveHttp;
    }

    public boolean saveSucceeded() { return lastSaveHttp.startsWith("200") && !lastGrnNo.isEmpty(); }

    // ---- list --------------------------------------------------------------------------------------------------------

    public int search(LocalDate from, LocalDate to) {
        ui.pickDate("gl-from", day(from));
        ui.pickDate("gl-to", day(to));
        return search();
    }

    public int search() {
        try {
            page.waitForResponse(r -> r.url().contains("/api/inventory/grn/documents") && !r.url().contains("/lines"),
                    new Page.WaitForResponseOptions().setTimeout(60000), () -> ui.button("Search").click());
        } catch (Exception e) {
            System.out.println("GRN: Search got no answer - " + PurchaseUi.firstLine(e));
        }
        ui.pause(1500);
        return ui.listRows().count();
    }

    private Locator rowOf(String number) { return ui.listRows().filter(new Locator.FilterOptions().setHasText(number)).first(); }

    public boolean listed(String number) { return ui.listRows().filter(new Locator.FilterOptions().setHasText(number)).count() > 0; }

    public String rowText(String number) { return PurchaseUi.clean(rowOf(number).innerText()); }

    public String selectRow(String number) {
        // the list redraws after a search, so a click can be lost: click again until the row is marked as selected
        for (int i = 0; i < 6; i++) {
            rowOf(number).locator("td").nth(1).click();
            ui.pause(2000);
            if (String.valueOf(rowOf(number).getAttribute("class")).matches(".*\\bsel\\b.*")) break;
        }
        ui.pause(500);
        Locator details = page.locator("main table").nth(1).locator("tbody tr");
        return details.count() == 0 ? "" : PurchaseUi.clean(details.first().innerText());
    }

    public String export() {
        try {
            return page.waitForDownload(new Page.WaitForDownloadOptions().setTimeout(20000), () -> ui.button("Export").click())
                    .suggestedFilename();
        } catch (Exception e) {
            return "";
        }
    }

    /** A report tab left open would be reused by the next Print, so close it first. */
    public void closeReportTabs() {
        for (Page other : new ArrayList<>(page.context().pages()))
            if (other != page && other.url().contains("/print/")) other.close();
        page.bringToFront();
    }

    public PdfReport.Result print() {
        closeReportTabs();
        int tabs = page.context().pages().size();
        // the first Print on screen is the item line's (barcode label); the GRN's own Print is the last
        page.locator("main button:visible").filter(text("Print")).last().click();
        return PdfReport.capture(page, tabs, 20000);
    }

    private Locator lineButton(String name) {
        return page.locator("main table").nth(1).locator("tbody button").filter(text(name)).first();
    }

    public PdfReport.Result printLine() {
        closeReportTabs();
        int tabs = page.context().pages().size();
        lineButton("Print").click();
        return PdfReport.capture(page, tabs, 20000);
    }

    public boolean lineAttachmentEnabled() {
        return lineButton("Attachment").count() > 0 && lineButton("Attachment").isEnabled();
    }

    public String openLineAttachment() {
        lineButton("Attachment").click();
        ui.pause(2000);
        String shown = dialogText();
        if (!shown.isEmpty()) pressInDialog("Close");
        return shown;
    }

    public String filterStore(String name) { return ui.choose("gl-store", 0, name); }

    public String filterSupplier(String name) { return ui.choose("gl-sup", 0, name); }

    /** The Item filter only offers names for real key presses. */
    public String filterItem(String name) {
        Locator box = page.locator("#gl-item");
        box.click();
        box.fill("");
        box.pressSequentially(name, new Locator.PressSequentiallyOptions().setDelay(90));
        try { ui.options().first().waitFor(new Locator.WaitForOptions().setTimeout(20000)); }
        catch (Exception e) { return ""; }
        String picked = PurchaseUi.clean(ui.options().first().innerText());
        ui.options().first().click();
        ui.pause(800);
        return picked;
    }

    public boolean listButtonEnabled(String name) { return ui.button(name).count() > 0 && ui.button(name).isEnabled(); }

    public boolean openUpdate() {
        ui.button("Update GRN").click();
        ui.pause(3000);
        return page.url().contains(ROUTE + "/") && page.url().contains("/edit");
    }

    public boolean back() {
        page.locator("main a, main button").filter(text("Back")).first().click();
        ui.pause(2500);
        return page.url().replaceFirst("\\?.*", "").endsWith(ROUTE);
    }

    /** Ticks Approve on the given GRN; only ever call this for the GRN the test created. */
    public String approve(String number) {
        closeMessages();
        rowOf(number).locator("input[aria-label^='Approve']").first().click();
        ui.pause(2000);
        Locator yes = ui.confirmYes();
        if (yes.count() > 0) yes.first().click();
        lastMessage = messages();
        return lastMessage;
    }

    public String approvedBy(String number) { return ui.cell(rowOf(number), "Approved by"); }

    /** Ticks Cancel on the GRN, whose row must be selected; returns the text of the remark dialog. */
    public String openCancel(String number) {
        closeMessages();
        rowOf(number).locator("input[aria-label^='Cancel']").first().click();
        ui.pause(2000);
        return dialogText();
    }

    /** Fills the remark in the cancel dialog and clicks OK; returns the message shown. */
    public String confirmCancel(String remark) {
        closeMessages();
        ui.fill(page.locator("#gl-rm"), remark);
        dialog().locator("button:visible").filter(text("OK")).first().click();
        lastMessage = messages();
        return lastMessage;
    }

    /** Clicks Convert into GRN for the selected consignment GRN; true when the convert form opens. */
    public boolean openConvert() {
        closeMessages();
        ui.button("Convert into GRN").click();
        try { page.waitForURL(u -> u.contains("/convert"), new Page.WaitForURLOptions().setTimeout(15000)); }
        catch (Exception e) { return false; }
        ui.pause(4000);
        return true;
    }

    public String cancelledRemark(String number) { return ui.cell(rowOf(number), "Cancelled remark"); }

    // ---- services, purchase order and update --------------------------------------------------------------------------

    public String enterQuantity(String quantity) { return ui.fill(page.locator("#ge-qty"), quantity); }

    private Locator lineBox(String label) { return ui.listRows().first().locator("input[aria-label='" + label + "']").first(); }

    public String lineValue(String label) { return lineBox(label).count() == 0 ? "" : lineBox(label).inputValue(); }

    public String fillLine(String label, String value) { return ui.fill(lineBox(label), value); }

    public String chooseReceivedBy(String name) { return ui.choose("ge-rec", 0, name); }

    public String enterRemark(String text) { return ui.fill(page.locator("#ge-rm"), text); }

    /**
     * In PO Listing, picks the newest order that carries the Purchase Order script's own data (quantity 10, FOC 1, rate 5),
     * so nobody else's order is received. Returns the PO number and item, or "" when there is none.
     */
    public String pickOwnPurchaseOrder(LocalDate from) {
        ui.pickDate("ps-from", day(from));
        dialog().locator("button:visible").filter(text("Search")).first().click();
        Locator orders = dialog().locator("table").nth(0).locator("tbody tr:has(input)");
        for (int i = 0; i < 20 && orders.count() == 0; i++) ui.pause(700);
        ui.pause(1000);
        for (int i = orders.count() - 1, tried = 0; i >= 0 && tried < 6; i--, tried++) {
            Matcher no = Pattern.compile("\\bP[A-Z]*O\\d+").matcher(orders.nth(i).innerText());
            if (!no.find()) continue;
            Locator box = orders.nth(i).locator("input").first();
            box.click();
            Locator items = dialog().locator("table").nth(1).locator("tbody tr").filter(new Locator.FilterOptions().setHasText(no.group()));
            for (int k = 0; k < 10 && items.count() == 0; k++) ui.pause(600);
            String item = items.count() == 0 ? "" : PurchaseUi.clean(items.first().innerText());
            if (item.matches(".*\\s10(\\.0+)?\\s1(\\.0+)?\\s5(\\.0+)?\\s.*")) {
                items.first().locator("input[type=checkbox]").check();
                ui.pause(600);
                return item;
            }
            if ("checkbox".equals(box.getAttribute("type")) && box.isChecked()) { box.click(); ui.pause(800); }
        }
        return "";
    }

    /** Quantity of the selected GRN's first line as the list shows it. */
    public String detailsText() {
        Locator rows = page.locator("main table").nth(1).locator("tbody tr");
        return rows.count() == 0 ? "" : PurchaseUi.clean(rows.first().innerText());
    }
}
