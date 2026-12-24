package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Inventory &gt; Point Of Sale &gt; Quotation Estimation in the new nHIS UI: list with Search / Print / Attachment, and the Add form
 * with pharmacy items and bill templates (Billing &gt; Bill Estimation is a different screen that shares the save service).
 */
public class QuotationEstimation extends BasePage {

    public static final String ROUTE = "/billing/quotation-estimation";

    public final PurchaseUi ui;

    public QuotationEstimation(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public boolean openList() { return ui.open("Inventory", "Point Of Sale", ROUTE) && ui.ready("Search"); }

    public boolean openAddForm() {
        if (!page.url().replaceFirst("\\?.*", "").endsWith(ROUTE) && !openList()) return false;
        ui.action("Add").click();
        boolean ready = ui.ready("Submit");
        ui.pause(1500);
        return ready;
    }

    // ---- form ----------------------------------------------------------------------------------------------------------

    public void chooseType(String label) {
        page.getByLabel(label, new Page.GetByLabelOptions().setExact(true)).first().check();
        ui.pause(1200);
    }

    /** Enters the MRN and clicks Find Patient; returns the name that was filled in, or "" (then see {@link #lastMessage}). */
    public String findPatient(String mrn) {
        page.locator("#be-mrn").fill(mrn);
        lastMessage = "";
        ui.action("Find Patient").click();
        for (int i = 0; i < 24; i++) {
            ui.pause(500);
            lastMessage = ui.toastNow();
            if (!ui.value("#be-fn").isEmpty() || !lastMessage.isEmpty()) break;
        }
        ui.pause(1500);
        return ui.value("#be-fn");
    }

    /** Fills the form of an External Patient; returns what was chosen, "" when a dropdown stayed empty. */
    public String fillExternal(String name, String today, String wantedStore) {
        chooseType("External Patient");
        ui.fill(page.locator("#be-fn"), name);
        ui.fill(page.locator("#be-mob"), "123456789");
        ui.fill(page.locator("#be-age"), "30");
        String gender = ui.choose("be-gender", 0, "Female");
        if (ui.value("#be-date").isEmpty()) ui.pickDate("be-date", today);
        String store = ui.choose("be-store", 0, wantedStore);
        String payor = ui.choose("be-co", 0, "SELFPAY / CASH CUSTOMER", "SELFPAY");
        ui.pause(3000);                       // choosing the company sets the pricing policy again
        if (ui.chosen("be-tariff").toLowerCase().contains("select")) ui.choose("be-tariff", 0, "SELFPAY");
        ui.choose("be-class", 0, "Out Patient");
        ui.pause(1000);
        String tariff = ui.chosen("be-tariff"), cls = ui.chosen("be-class");
        boolean ok = !gender.isEmpty() && !store.isEmpty() && !payor.isEmpty() && !tariff.toLowerCase().contains("select") && !cls.toLowerCase().contains("select");
        lastForm = name + ", " + gender + ", " + store + ", " + payor + ", " + tariff + ", " + cls;
        return ok ? lastForm : "";
    }

    /** What {@link #fillExternal} left in the form, also when something stayed empty. */
    public String lastForm = "";

    public String lastMessage = "";

    public String chooseTemplate(String name) { return ui.choose("be-tpl", 0, name); }

    public String addTemplate() { return ui.act(ui.action("Add Bill Template"), 4000); }

    // ---- items ---------------------------------------------------------------------------------------------------------

    /** Types the item's name and picks it; true when its code is filled in. */
    public boolean pickItem(String text, String code) {
        ui.pickSuggestion("main #be-iname", text, code);
        return ui.value("main #be-icode").equals(code);
    }

    private Locator batchList() { return page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Batch List")); }

    /** Enter in Code opens the Batch List; returns one text per batch: name | batch | expiry | MRP | factor | quantity. */
    public java.util.List<String> openBatches() {
        page.locator("main #be-icode").press("Enter");
        java.util.List<String> out = new java.util.ArrayList<>();
        Locator rows = batchList().locator(".ag-row");
        for (int i = 0; i < 24 && rows.count() == 0; i++) ui.pause(500);
        ui.pause(800);
        for (int i = 0; i < rows.count(); i++) {
            java.util.List<String> cells = new java.util.ArrayList<>();
            for (String c : rows.nth(i).locator("[role=gridcell]").allInnerTexts()) cells.add(PurchaseUi.clean(c));
            out.add(String.join(" | ", cells));
        }
        return out;
    }

    /** Clicks the first batch; true when the list closed. */
    public boolean chooseBatch() {
        batchList().locator(".ag-row [role=gridcell]").first().click();
        for (int i = 0; i < 10 && batchList().count() > 0; i++) ui.pause(400);
        return batchList().count() == 0;
    }

    /** Quantity + Enter; returns the number of lines. */
    public int addItem(String quantity) {
        int before = serviceCount();
        Locator q = page.locator("main #PSqty");
        q.click();
        q.press("Control+a");
        q.pressSequentially(quantity);
        q.press("Enter");
        for (int i = 0; i < 16 && serviceCount() == before; i++) ui.pause(500);
        ui.pause(600);
        return serviceCount();
    }

    public void unitPrice(int index, String price) {
        Locator box = services().nth(index).locator("input[aria-label^='Unit price']").first();
        box.fill(price);
        box.press("Tab");
        ui.pause(1000);
    }

    private Locator services() {
        return page.locator("main .ag-row:visible").filter(new Locator.FilterOptions().setHas(page.locator("button")));
    }

    public int serviceCount() { return services().count(); }

    public String service(int index) { return PurchaseUi.clean(services().nth(index).innerText()); }

    private static double money(String s) { return Double.parseDouble(s.replace(",", "")); }

    /** Total Amount (last column) of one service. */
    public double serviceAmount(int index) {
        Matcher m = Pattern.compile("([\\d,]+\\.\\d{2})\\s*$").matcher(service(index));
        return m.find() ? money(m.group(1)) : 0;
    }

    public double servicesTotal() {
        double sum = 0;
        for (int i = 0; i < serviceCount(); i++) sum += serviceAmount(i);
        return sum;
    }

    /** The screen's Total Bill Amount. */
    public double total() {
        Matcher m = Pattern.compile("Total Bill Amount\\s*:?\\s*([\\d,]+(?:\\.\\d+)?)").matcher(PurchaseUi.clean(page.locator("main").innerText()));
        return m.find() ? money(m.group(1)) : 0;
    }

    public void removeService(int index) {
        services().nth(index).locator("button").first().click();
        ui.pause(1000);
        Locator yes = ui.confirmYes();
        if (yes.count() > 0) yes.click();
        ui.pause(1000);
    }

    public String submit() { return ui.act(ui.button("Submit"), 40000); }

    public String printForm() { return ui.act(ui.action("Print"), 5000); }

    public String cancel() {
        ui.button("Cancel").click();
        ui.pause(1500);
        return ui.value("#be-mrn") + ui.value("#be-fn");
    }

    public boolean back() {
        ui.action("Back").click();
        ui.pause(2500);
        return page.url().replaceFirst("\\?.*", "").endsWith(ROUTE);
    }

    // ---- list ----------------------------------------------------------------------------------------------------------

    public int search() {
        ui.searchList("/api/billing/bill-estimation/list");
        return services().count();
    }

    public int rowsOf(String text) { return services().filter(new Locator.FilterOptions().setHasText(text)).count(); }

    public String rowText(String text) { return PurchaseUi.clean(services().filter(new Locator.FilterOptions().setHasText(text)).first().innerText()); }

    public Locator rowButton(String text, String label) {
        return services().filter(new Locator.FilterOptions().setHasText(text)).first().locator("button[aria-label^='" + label + "'], button:text-is('" + label + "')").first();
    }

    public void filterList(String text) { page.locator("main input[placeholder*='Search'], main input[aria-label*='Search']").first().fill(text); ui.pause(1200); }

    /** Opens the row's Attachment dialog and closes it again; returns what it showed. */
    public String attachment(String text) {
        rowButton(text, "Attachment").click();
        ui.pause(2500);
        Locator d = page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Document"));
        if (d.count() == 0) return "";
        String shown = PurchaseUi.clean(d.last().innerText());
        d.last().locator("button:text-is('Close')").last().click();
        ui.pause(800);
        return shown.substring(0, Math.min(120, shown.length()));
    }
}
