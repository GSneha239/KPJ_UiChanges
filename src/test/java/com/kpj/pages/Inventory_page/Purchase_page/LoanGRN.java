package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Inventory &gt; Purchase &gt; Loan GRN in the new nHIS UI: the list (Loan In / Return Loan Out, filters, Print, barcode, UTL attachment,
 * Modify, Cancel) and New &gt; Store, Supplier, invoice &gt; item, batch, expiry, quantity + Enter &gt; Save.
 */
public class LoanGRN extends BasePage {

    private static final String ROUTE = "/inventory/loan-grn";
    private static final String LIST_API = "/loan-grn/list";

    public final PurchaseUi ui;

    public LoanGRN(Page page) { super(page); this.ui = new PurchaseUi(page); }

    private static String day(LocalDate d) { return d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); }

    private static Locator.FilterOptions text(String exact) {
        return new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + exact + "\\s*$"));
    }

    /** The open dialog with this title. */
    public Locator dialog(String title) {
        return page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHasText(title)).last();
    }

    private Locator inDialog(String title, String button) { return dialog(title).locator("button:visible").filter(text(button)).first(); }

    public void closeDialog(String title) {
        if (dialog(title).count() == 0) return;
        page.keyboard().press("Escape");
        ui.pause(900);
        if (dialog(title).count() > 0 && inDialog(title, "Close").count() > 0) inDialog(title, "Close").click();
        ui.pause(600);
    }

    // ---- list ----------------------------------------------------------------------------------------------------------

    public boolean navigateViaMenu() { return ui.open(ROUTE) && ui.ready("Search"); }

    /** Loan In / Return Loan Out / Return Loan In / Material / Services: a radio button, on the list or on the form. */
    public void chooseType(String name) {
        page.locator("main label").filter(text(name)).first().click();
        ui.pause(2000);
    }

    /** Store and both dates picked, then Search; returns the number of rows. */
    public int search(String store, LocalDate from, LocalDate to) {
        ui.choose("lg-store", 0, store);
        ui.pickDate("lg-from", day(from));
        ui.pickDate("lg-to", day(to));
        return search();
    }

    public int search() { return ui.searchList(LIST_API); }

    public Locator row(String number) { return ui.listRows().filter(new Locator.FilterOptions().setHasText(number)).first(); }

    public boolean listed(String number) { return ui.listRows().filter(new Locator.FilterOptions().setHasText(number)).count() > 0; }

    public String rowText(String number) { return listed(number) ? PurchaseUi.clean(row(number).innerText()) : number + " is not listed"; }

    /** True when every row on screen has this Approval status. */
    public boolean everyRowIs(String status) {
        for (int i = 0; i < ui.listRows().count(); i++)
            if (!ui.cell(ui.listRows().nth(i), "Approval status").equalsIgnoreCase(status)) return false;
        return true;
    }

    /** Selects the record; returns its item line shown below the list. */
    public String select(String number) {
        row(number).locator("input[type=radio]").first().click();
        ui.pause(3000);
        return itemsTable().locator("tbody tr").count() == 0 ? "" : PurchaseUi.clean(itemsTable().locator("tbody").innerText());
    }

    private Locator itemsTable() { return page.locator("main table").nth(1); }

    /** The first item line's cell under the column named {@code head} (list) */
    public String itemCell(String head) { return tableCell(itemsTable(), head); }

    private static String tableCell(Locator table, String head) {
        List<String> heads = table.locator("thead th").allInnerTexts();
        for (int i = 0; i < heads.size(); i++)
            if (PurchaseUi.clean(heads.get(i)).equalsIgnoreCase(head))
                return PurchaseUi.clean(table.locator("tbody tr").first().locator("td").nth(i).innerText());
        return "";
    }

    // ---- barcode, UTL attachment ---------------------------------------------------------------------------------------------

    /** Print on the item line (list or form); returns what the Barcode dialog shows. */
    public String openBarcode() {
        page.locator("main tbody button").filter(text("Print")).first().click();
        ui.pause(2000);
        return dialog("Barcode").count() == 0 ? "" : PurchaseUi.clean(dialog("Barcode").innerText());
    }

    public String saveBarcode() { return ui.act(inDialog("Barcode", "Save"), 15000); }

    private Locator lineAttachment() { return itemsTable().locator("tbody button").filter(text("Attachment")).first(); }

    public boolean lineAttachmentEnabled() { return lineAttachment().count() > 0 && lineAttachment().isEnabled(); }

    public boolean tickUtl() {
        Locator utl = itemsTable().locator("tbody input[aria-label^='UTL']").first();
        if (!utl.isChecked()) utl.click();
        ui.pause(1000);
        return utl.isChecked();
    }

    public boolean openLineAttachment() {
        lineAttachment().click();
        ui.pause(2000);
        return dialog("UTL attach document").count() > 0;
    }

    public String saveAttachment() { return ui.act(inDialog("UTL attach document", "Save"), 30000); }

    /** Chooses a small picture and clicks Add; returns the file name when the dialog lists it. */
    public String addPicture() {
        try {
            Path picture = Files.createTempFile("loan-grn-", ".png");
            Files.write(picture, Base64.getDecoder().decode(
                    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhWmIQwAAAABJRU5ErkJggg=="));
            dialog("UTL attach document").locator("input[type=file]").setInputFiles(picture);
            ui.pause(800);
            inDialog("UTL attach document", "Add").click();
            ui.pause(1500);
            String name = picture.getFileName().toString();
            return dialog("UTL attach document").innerText().contains(name) ? name : "";
        } catch (Exception e) {
            System.out.println("LoanGRN: attachment - " + PurchaseUi.firstLine(e));
            return "";
        }
    }

    /** View attachment in the record's row; returns what the Attachments dialog lists. */
    public String viewAttachments(String number) {
        Locator view = row(number).locator("button").filter(new Locator.FilterOptions().setHasText("View attachment"))
                .or(row(number).locator("button[aria-label*='View attachment']")).first();
        if (view.count() == 0) return "";
        view.click();
        ui.pause(2000);
        String shown = dialog("Attachments").count() == 0 ? "" : PurchaseUi.clean(dialog("Attachments").innerText());
        closeDialog("Attachments");
        return shown;
    }

    // ---- modify, cancel: only for records the test made ------------------------------------------------------------------------

    private Locator modifyButton(String number) { return row(number).locator("button").filter(text("Modify")).first(); }

    public boolean modifyEnabled(String number) { return modifyButton(number).isEnabled(); }

    public boolean openModify(String number) {
        modifyButton(number).click();
        return ui.ready("Modify") && page.url().contains("/edit");
    }

    public String saveModify() { return ui.act(ui.button("Modify"), 40000); }

    public boolean openCancel(String number) {
        row(number).locator("input[aria-label^='Cancel']").first().click();
        ui.pause(1500);
        return dialog("Cancel GRN").count() > 0;
    }

    public String confirmCancel(String remark) {
        if (!remark.isEmpty()) page.locator("#lg-cr").fill(remark);
        return ui.act(inDialog("Cancel GRN", "OK"), 30000);
    }

    // ---- new Loan GRN ----------------------------------------------------------------------------------------------------------

    public boolean clickNew() {
        ui.button("New").click();
        return ui.ready("Save") && page.url().contains(ROUTE + "/new");
    }

    public boolean back() {
        ui.button("Back").click();
        ui.pause(2000);
        return ui.ready("Search") && !page.url().contains("/new");
    }

    public String pickItem(String name, String code) { return ui.pickSuggestion("#le-name", name, code); }

    /** Enter in the empty Batch box opens the Batch list; picks New Batch. */
    public String openBatchListAndPickNew() {
        page.locator("#le-batch").click();
        page.locator("#le-batch").press("Enter");
        ui.pause(3000);
        if (dialog("Batch list").count() == 0) return "";
        int batches = dialog("Batch list").locator("tbody tr").count();
        dialog("Batch list").locator("tbody tr").filter(new Locator.FilterOptions().setHasText("New Batch")).first().click();
        ui.pause(1200);
        return dialog("Batch list").count() == 0 ? batches + " row(s) listed; New Batch chosen" : "";
    }

    public String enterBatch(String batch) { return ui.fill(page.locator("#le-batch"), batch); }

    /** This box has no calendar, so the date is typed. */
    public String enterExpiry(LocalDate d) { return ui.fill(page.locator("#le-exp"), day(d)); }

    /** Types an expiry date and presses Enter; returns the message shown. */
    public String tryExpiry(LocalDate d) {
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(500);
        page.locator("#le-exp").fill(day(d));
        page.locator("#le-exp").press("Enter");
        String seen = "";
        for (int i = 0; i < 8 && seen.isEmpty(); i++) { ui.pause(300); seen = ui.toastNow(); }
        return seen;
    }

    /** Quantity + Enter; returns the message shown, "" when the line was simply added. */
    public String enterQuantity(String quantity) {
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(500);
        Locator box = page.locator("#le-qty");
        box.fill(quantity);
        box.press("Enter");
        String seen = "";
        for (int i = 0; i < 8 && seen.isEmpty(); i++) { ui.pause(300); seen = ui.toastNow(); }
        return seen;
    }

    public int lines() { return ui.listRows().count(); }

    public String lineText() { return lines() == 0 ? "" : PurchaseUi.clean(ui.listRows().first().innerText()); }

    /** The first line's cell on the form. */
    public String lineCell(String head) { return tableCell(page.locator("main table").first(), head); }

    public String deleteLine() { return ui.act(page.locator("main tbody button[aria-label^='Delete']").first(), 10000); }

    public String save() { return ui.act(ui.button("Save"), 40000); }

    // ---- Return Loan Out ---------------------------------------------------------------------------------------------------------

    public boolean openLoanOutSearch(String store, String supplier) {
        ui.choose("le-store", 0, store);
        ui.choose("le-sup", 0, supplier);
        ui.button("Search item").click();
        ui.pause(2500);
        return loanOutDialog().count() > 0;
    }

    private Locator loanOutDialog() { return ui.dialog("#ls-no"); }

    public int searchLoanOuts(LocalDate from) {
        ui.pickDate("ls-from", day(from));
        loanOutDialog().locator("button:visible").filter(text("Search")).first().click();
        Locator rows = loanOutDialog().locator("table").first().locator("tbody tr:has(input)");
        for (int i = 0; i < 30 && rows.count() == 0; i++) ui.pause(700);
        return rows.count();
    }

    public void closeLoanOutSearch() {
        if (loanOutDialog().count() == 0) return;
        loanOutDialog().locator("button:visible").filter(text("Close")).last().click();
        ui.pause(900);
    }
}
