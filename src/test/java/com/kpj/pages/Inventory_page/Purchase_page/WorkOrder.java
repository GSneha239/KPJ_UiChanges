package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Inventory &gt; Purchase &gt; Work Order in the new nHIS UI: the list (dates, Store, Supplier, Print, Attachment,
 * Cancel) and New &gt; Store, Supplier, Date, item code / name / quantity + Enter &gt; price &gt; Save.
 */
public class WorkOrder extends BasePage {

    private static final String ROUTE = "/inventory/work-order";

    private final PurchaseUi ui;

    public WorkOrder(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public String lastSaveHttp = "", lastDiagnostics = "";

    private static String day(LocalDate d) { return d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); }

    private static Pattern exact(String text) { return Pattern.compile("^\\s*" + text + "\\s*$"); }

    private static Locator.FilterOptions text(String exactText) { return new Locator.FilterOptions().setHasText(exact(exactText)); }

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

    public int search(LocalDate from, LocalDate to, String store) {
        ui.pickDate("wo-from", day(from));
        ui.pickDate("wo-to", day(to));
        ui.choose("wo-store", 0, store);
        try {
            page.waitForResponse(r -> r.url().contains("/api/inventory/work-order/documents"),
                    new Page.WaitForResponseOptions().setTimeout(60000), () -> ui.button("Search").click());
        } catch (Exception e) {
            System.out.println("WorkOrder: Search got no answer - " + PurchaseUi.firstLine(e));
        }
        ui.pause(1500);
        return ui.listRows().count();
    }

    public List<String> numbers() {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < ui.listRows().count(); i++) out.add(ui.cell(ui.listRows().nth(i), "WO no."));
        return out;
    }

    private Locator rowOf(String number) { return ui.listRows().filter(new Locator.FilterOptions().setHasText(number)).first(); }

    public String supplierOf(String number) { return ui.cell(rowOf(number), "Supplier name"); }

    public String rowText(String number) { return PurchaseUi.clean(rowOf(number).innerText()); }

    public String selectRow(String number) {
        rowOf(number).locator("td").first().click();
        ui.pause(2500);
        Locator details = page.locator("main table").nth(1).locator("tbody tr");
        return details.count() == 0 ? "" : PurchaseUi.clean(details.first().innerText());
    }

    public PdfReport.Result print() {
        closeMessages();
        int tabs = page.context().pages().size();
        ui.button("Print").click();
        return PdfReport.capture(page, tabs, 20000);
    }

    /** Attaches a small picture to the order through its Attachment dialog and saves. */
    public String attachFile(String number) {
        closeMessages();
        rowOf(number).locator("button").filter(text("Attachment")).first().click();
        ui.pause(2000);
        Locator dialog = ui.dialog("#wf-file");
        if (dialog.count() == 0) return "";
        try {
            Path picture = Files.createTempFile("work-order-", ".png");
            Files.write(picture, Base64.getDecoder().decode(
                    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhWmIQwAAAABJRU5ErkJggg=="));
            dialog.locator("#wf-file").setInputFiles(picture);
        } catch (Exception e) {
            return "Could not attach: " + PurchaseUi.firstLine(e);
        }
        ui.pause(800);
        dialog.locator("button:visible").filter(text("Add")).first().click();
        ui.pause(1500);
        String toast = ui.submit(dialog.locator("button:visible").filter(text("Save")).first());
        ui.pause(1000);
        if (dialog.count() > 0) dialog.locator("button:visible").filter(text("Close")).first().click();
        ui.pause(800);
        return toast;
    }

    private Locator cancelBox(String number) { return rowOf(number).locator("input[aria-label^='Cancel work order']").first(); }

    private Locator question() { return page.locator("[role=dialog]:visible, [role=alertdialog]:visible").last(); }

    /** Selects Cancel WO on the order; what the window that opens asks. Only ever call this for the order the test created. */
    public String selectCancel(String number) {
        closeMessages();
        cancelBox(number).click();
        ui.pause(1500);
        return question().count() == 0 ? "" : PurchaseUi.clean(question().innerText());
    }

    /** Clicks OK in the window that Cancel WO opened; the message shown. */
    public String confirmCancel() { return ui.submit(question().locator("button:visible").filter(text("OK")).first()); }

    /** True when the list shows the order as cancelled and Cancel WO stays selected. */
    public boolean isCancelled(String number) { return rowText(number).contains("Cancelled") && cancelBox(number).isChecked(); }

    /** The value in the first line of Work order items under this heading; an order must be selected. */
    public String itemValue(String head) {
        Locator table = page.locator("main table").nth(1);
        List<String> heads = table.locator("thead th").allInnerTexts();
        for (int i = 0; i < heads.size(); i++)
            if (PurchaseUi.clean(heads.get(i)).equalsIgnoreCase(head)) return PurchaseUi.clean(table.locator("tbody tr").first().locator("td").nth(i).innerText());
        return "";
    }

    // ---- new work order ----------------------------------------------------------------------------------------------

    public String filterSupplier(String name) { return ui.choose("wo-sup", 0, name); }

    public boolean inList(String number) {
        return ui.listRows().filter(new Locator.FilterOptions().setHasText(number)).count() > 0;
    }

    public boolean back() {
        ui.pause(2000);   // a click while the new form is still loading is ignored
        page.locator("main a, main button").filter(text("Back")).first().click();
        try { page.waitForURL(u -> u.replaceFirst("\\?.*", "").endsWith(ROUTE), new Page.WaitForURLOptions().setTimeout(20000)); }
        catch (Exception ignore) { }
        return onList();
    }

    public boolean clickNew() {
        ui.dismissPrompt();
        page.locator("main a, main button").filter(text("New")).first().click();
        return ui.ready("Save");   // the Terms button's text carries a count, so it is no landmark
    }

    /** The number shown on the Terms and condition button; empty when the order has no terms. */
    public String termsCount() {
        return page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText("Terms and condition"))
                .first().innerText().replaceAll("\\D", "");
    }

    public String chooseStore(String name) { return ui.choose("wn-store", 0, name); }

    public String chooseSupplier(String name) { return ui.choose("wn-sup", 0, name); }

    public String chooseAuthoriser() { return ui.choose("wn-auth", 0); }

    public String saveExpectingRefusal() {
        closeMessages();
        ui.button("Save").click();
        return messages();
    }

    public String pickDate(LocalDate d) { return ui.pickDate("wn-date", day(d)); }

    public int addLine(String code, String name, String quantity) {
        ui.fill(page.locator("#wn-code"), code);
        ui.fill(page.locator("#wn-name"), name);
        ui.fill(page.locator("#wn-qty"), quantity);
        page.locator("#wn-qty").press("Enter");
        ui.pause(1500);
        return lines();
    }

    public int lines() { return ui.listRows().count(); }

    public String lineText() { return lines() == 0 ? "" : PurchaseUi.clean(ui.listRows().first().innerText()); }

    private Locator box(String label) { return page.locator("main tbody input[aria-label^='" + label + "']").first(); }

    public void deleteLine() {
        page.locator("main tbody button[aria-label^='Delete']").first().click();
        ui.pause(1000);
        Locator yes = ui.confirmYes();
        if (yes.count() > 0) yes.first().click();
        ui.pause(1000);
    }

    public String enter(String label, String value) {
        String entered = ui.fill(box(label), value);
        box(label).press("Tab");
        ui.pause(800);
        return entered;
    }

    public String value(String id) { return page.locator("#" + id).inputValue(); }

    /** Terms and condition dialog: picks a payment term and a term, adds a remark, presses Add and Ok. */
    public String addTerms(String remark) {
        ui.button("Terms and condition").click();
        ui.pause(2000);
        Locator dialog = ui.dialog("#tc-rm");
        if (dialog.count() == 0) return "";
        StringBuilder chosen = new StringBuilder();
        Locator selects = dialog.locator("p-select:visible");
        for (int i = 0; i < selects.count(); i++) {
            selects.nth(i).click();
            ui.pause(1200);
            if (ui.options().count() > 0) {
                chosen.append(PurchaseUi.clean(ui.options().first().innerText())).append("; ");
                ui.options().first().click();
                ui.pause(800);
            } else {
                page.keyboard().press("Escape");
            }
            if (page.locator(".p-select-overlay:visible").count() > 0) { page.keyboard().press("Escape"); ui.pause(800); }
        }
        ui.fill(dialog.locator("#tc-rm"), remark);
        dialog.locator("button:visible").filter(text("Add")).first().click();
        ui.pause(1200);
        int added = dialog.locator("tbody tr:has(button)").count();
        dialog.locator("button:visible").filter(text("Ok")).first().click();
        ui.pause(1200);
        return added > 0 ? chosen + remark : "";
    }

    public String save() {
        closeMessages();
        String toast = ui.submit(ui.button("Save"));
        lastSaveHttp = ui.lastHttp;
        lastDiagnostics = ui.lastDiagnostics;
        return toast;
    }

    public boolean onList() { return page.url().replaceFirst("\\?.*", "").endsWith(ROUTE); }

    public static boolean isSuccess(String toast) {
        return PurchaseUi.isSuccess(toast) || (toast != null && toast.toLowerCase().contains("cancel") && toast.toLowerCase().contains("success"));
    }
}
