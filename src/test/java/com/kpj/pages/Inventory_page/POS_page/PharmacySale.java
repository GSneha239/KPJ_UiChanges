package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Inventory &gt; Point Of Sale &gt; Pharmacy Sale (the old POS &gt; Pharmacy Sale/Dispense) in the new nHIS UI. */
public class PharmacySale extends BasePage {

    public static final String ROUTE = "/pharmacy/sale";

    public enum Outcome { MARK_VISIT_CONFIRM, LOADED, NOT_LOADED }

    public final PurchaseUi ui;
    public String lastMessage = "", lastDialog = "";

    public PharmacySale(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public boolean navigateViaMenu() {
        boolean ok = ui.open("Inventory", "Point Of Sale", ROUTE) && ui.ready("Save");
        closeMimsBanner();
        return ok;
    }

    /** "MIMS Service Unavailable" covers the top of the screen: CLOSE it. */
    public void closeMimsBanner() {
        Locator close = page.locator("button:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*CLOSE\\s*$")));
        if (close.count() > 0 && page.getByText("MIMS Service Unavailable").count() > 0) try { close.first().click(new Locator.ClickOptions().setTimeout(3000)); ui.pause(500); } catch (Exception ignore) { }
    }

    public String selectStore(String name) { return ui.choose("ps-store", 0, name); }

    // ---- patient -------------------------------------------------------------------------------------------------------

    private Locator patientSearch() { return ui.dialog("#ps-uuid"); }

    /** MRNs (not pre-registration numbers) the Patient Search popup lists for a name. */
    public List<String> candidateMrns(String name) {
        List<String> out = new ArrayList<>();
        page.locator("main button[aria-label='Search patient']").first().click();
        ui.pause(2000);
        if (patientSearch().count() == 0) return out;
        patientSearch().locator("#ps-name").fill(name);
        patientSearch().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Search\\s*$"))).last().click();
        Locator hits = patientSearch().locator("tbody tr").filter(new Locator.FilterOptions().setHasText(Pattern.compile(name, Pattern.CASE_INSENSITIVE)));
        for (int i = 0; i < 45 && hits.count() == 0; i++) ui.pause(700);
        for (String t : hits.allInnerTexts()) {
            Matcher m = Pattern.compile("^\\s*(\\d{9,12})\\b").matcher(PurchaseUi.clean(t));
            if (m.find()) out.add(m.group(1));
        }
        patientSearch().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Close\\s*$"))).last().click();
        ui.pause(900);
        return out;
    }

    private Locator visitConfirm() {
        return page.locator("[role=alertdialog]:visible, [role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Visit of this Patient"));
    }

    public Outcome searchMrn(String mrn) {
        lastMessage = "";
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(500);
        page.locator("main #ps-mrn").fill(mrn);
        page.locator("main button[aria-label='Find patient']").first().click();
        for (int i = 0; i < 40; i++) {
            ui.pause(500);
            if (visitConfirm().count() > 0) { lastDialog = PurchaseUi.clean(visitConfirm().last().innerText()); return Outcome.MARK_VISIT_CONFIRM; }
            lastMessage = ui.toastNow();
            if (!lastMessage.isEmpty()) return Outcome.NOT_LOADED;
            if (i >= 16 && shows(mrn)) return Outcome.LOADED;   // the confirmation needs a few seconds to come
        }
        return Outcome.NOT_LOADED;
    }

    /** The Patient heading carries the loaded patient's MRN; the boxes alone can still hold the previous patient. */
    public boolean shows(String mrn) { return PurchaseUi.clean(page.locator("main").innerText()).contains("MRN " + mrn); }

    /** Leaves the screen and opens it again, so nothing of the previous patient is left. */
    public void reopen(String store) {
        ui.open("Inventory", "Point Of Sale", "/inventory/item-sale");
        ui.pause(1000);
        navigateViaMenu();
        selectStore(store);
    }

    public String patientName() { return ui.value("main #ps-fn"); }

    public String visitNo() { return ui.value("main #ps-visit"); }

    private boolean answerVisitConfirm(String answer) {
        Locator b = visitConfirm().last().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + answer + "\\s*$", Pattern.CASE_INSENSITIVE)));
        if (b.count() == 0) return false;
        b.first().click();
        ui.pause(1200);
        return true;
    }

    /** Yes (again while the confirmation is still there); true when the Mark Visit dialog opened. */
    public boolean yesToMarkVisit() {
        for (int i = 0; i < 3 && visitConfirm().count() > 0; i++) if (!answerVisitConfirm("Yes")) break;
        try { markVisit().waitFor(new Locator.WaitForOptions().setTimeout(15000)); } catch (Exception e) { return false; }
        ui.pause(2500);
        return true;
    }

    public void dismissConfirm() { for (int i = 0; i < 3 && visitConfirm().count() > 0; i++) if (!answerVisitConfirm("No")) break; }

    private Locator markVisit() { return ui.dialog("#mv-dept"); }

    /** "" when the list is empty. */
    public String chooseDepartment(String wanted) { return notEmpty(ui.choose("mv-dept", 0, wanted)); }

    /** Departments tried by {@link #chooseDepartmentWithDoctor}, each with what the server answered. */
    public String triedDepartments = "";

    /** The wanted department first, then others, until one unlocks the Doctor list; returns "department / doctor" or "". */
    public String chooseDepartmentWithDoctor(String wanted, int others) {
        triedDepartments = "";
        String preset = ui.chosen("mv-dept");      // the patient's own department is filled in already: keep it
        if (!preset.isEmpty() && !preset.toLowerCase().contains("select")) {
            String doctor = chooseDoctor();
            if (!doctor.isEmpty()) return preset + " / " + doctor;
        }
        for (int i = -1; i < others; i++) {
            java.util.List<String> http = new java.util.concurrent.CopyOnWriteArrayList<>();
            java.util.function.Consumer<com.microsoft.playwright.Response> listen = r -> {
                if (r.url().contains("/api/") && !r.url().contains("notifications") && !r.url().contains("/mims/"))
                    http.add(r.status() + " " + r.url().replaceFirst("^https?://[^/]+/api/", ""));
            };
            page.onResponse(listen);
            String department = i < 0 ? chooseDepartment(wanted) : notEmpty(ui.choose("mv-dept", i));
            String doctor = department.isEmpty() ? "" : chooseDoctor();
            page.offResponse(listen);
            triedDepartments += (triedDepartments.isEmpty() ? "" : "; ") + department + " -> " + (doctor.isEmpty() ? "Doctor locked or empty" : doctor) + " " + http;
            if (department.isEmpty()) return "";
            if (!doctor.isEmpty()) return department + " / " + doctor;
        }
        return "";
    }

    /** The Doctor list is locked until the department's doctors are loaded; "" when that does not happen. */
    public String chooseDoctor() {
        Locator box = markVisit().locator("p-select").filter(new Locator.FilterOptions().setHas(page.locator("#mv-doc"))).first();
        for (int i = 0; i < 12; i++) {
            if (!String.valueOf(box.getAttribute("class")).contains("p-disabled")) return notEmpty(ui.choose("mv-doc", 0));
            ui.pause(500);
        }
        return "";
    }

    private static String notEmpty(String s) { return s.toLowerCase().contains("no results") ? "" : s; }

    /** Clicks Mark Visit; returns the message shown. The dialog closes when the visit was marked. */
    public String clickMarkVisit() {
        String message = ui.act(markVisit().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Mark Visit\\s*$"))).first(), 5000);
        for (int i = 0; i < 20 && !markVisitOpen(); i++) { if (!patientName().isEmpty()) break; ui.pause(500); }
        return message;
    }

    /** True when the server accepted the last Mark Visit click. */
    public boolean visitMarked() { return ui.lastHttp.contains("200 POST /api/pharmacy/sale-entry/mark-visit"); }

    public boolean markVisitOpen() { return markVisit().count() > 0; }

    public void closeMarkVisit() {
        if (markVisitOpen()) { markVisit().locator("button:text-is('Close')").last().click(); ui.pause(900); }
    }

    // ---- items ---------------------------------------------------------------------------------------------------------

    /** Picks the item; returns the suggestion's text. */
    public String pickItem(String text, String wanted) { closeMimsBanner(); return ui.pickSuggestion("main #ps-name", text, wanted); }

    /** 30120 in "... Available Stock : 30120"; -1 when not shown. */
    public static long stock(String suggestion) {
        Matcher m = Pattern.compile("Available Stock\\s*:\\s*([\\d,]+)").matcher(suggestion);
        return m.find() ? Long.parseLong(m.group(1).replace(",", "")) : -1;
    }

    private Locator lines() { return page.locator("main table").first().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("button[aria-label='Delete line']"))); }

    public int lineCount() { return lines().count(); }

    public String lineValue(String label) {
        try { return lines().first().locator("[aria-label='" + label + "']").first().inputValue(); } catch (Exception e) { return ""; }
    }

    public int enterQuantity(String qty) {
        Locator q = page.locator("#PSqty");
        int before = lineCount();
        q.click();
        q.press("Control+a");
        q.pressSequentially(qty);
        q.press("Enter");
        lastMessage = "";
        for (int i = 0; i < 24 && lineCount() == before; i++) {
            ui.pause(500);
            if (!ui.toastNow().isEmpty()) lastMessage = ui.toastNow();
        }
        ui.pause(1000);
        return lineCount();
    }

    public int deleteLine() {
        lines().first().locator("button[aria-label='Delete line']").click();
        ui.pause(1000);
        Locator yes = ui.confirmYes();
        if (yes.count() > 0) { yes.click(); ui.pause(900); }
        return lineCount();
    }

    public String netAmount() { return ui.value("main input[aria-label='Net amount']"); }

    /** Scans (types + Enter) into the QR/Barcode box; returns the item code it filled in, else the message shown. */
    public String scanBarcode(String barcode) {
        closeMimsBanner();
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(500);
        Locator box = page.locator("main #ps-bar");
        box.click();
        box.fill("");
        box.pressSequentially(barcode);
        box.press("Enter");
        for (int i = 0; i < 16; i++) {
            ui.pause(500);
            if (!ui.toastNow().isEmpty()) return ui.toastNow();
            if (ui.value("main #ps-code").equals(barcode)) { ui.pause(1500); return barcode; }
        }
        return "";
    }

    /** A figure of the bottom panel, e.g. "RoundUp Amount" or "Concession Percentage". */
    public String figure(String label) {
        Locator f = page.locator("main .stat").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + label, Pattern.CASE_INSENSITIVE))).locator("strong");
        return f.count() == 0 ? "" : PurchaseUi.clean(f.first().innerText());
    }

    public String totalAmount() { return ui.value("main input[aria-label='Total amount']"); }

    public static double number(String s) { try { return Double.parseDouble(s.replace(",", "")); } catch (Exception e) { return Double.NaN; } }

    /** Round Up: "Add (+)" or "Subtract (-)"; returns the Net Amount as shown. */
    public String roundUp(String button) { ui.button(button).click(); ui.pause(1000); return netAmount(); }

    public boolean selected(String button) { return "true".equals(ui.button(button).getAttribute("aria-checked")); }

    /** Delivery At "Counter" / "Location"; true when Location Details can be typed in. */
    public boolean deliverAt(String where) { ui.button(where).click(); ui.pause(900); return page.locator("main #ps-locd").isEditable(); }

    public boolean itemEntryShown() { return page.locator("main #ps-name:visible").count() > 0; }

    /** Anything that lets the user choose a sale order: a popup, a field about an order, or the order's items. */
    public String saleOrderChoice() {
        for (String popup : page.locator("[role=dialog]:visible").allInnerTexts()) if (!PurchaseUi.clean(popup).isEmpty()) return "popup: " + PurchaseUi.clean(popup);
        for (String label : page.locator("main label:visible").allInnerTexts())
            if (label.toLowerCase().contains("order") && !PurchaseUi.clean(label).equalsIgnoreCase("Against Sale Order")) return "field: " + PurchaseUi.clean(label);
        return lineCount() > 0 ? lineCount() + " item line(s)" : "";
    }

    /** Point Of Sale &gt; Pharmacysaleorder: saves an order of 2 for the patient; returns the message. */
    public String createSaleOrder(String store, String mrn, String item, String code) {
        if (!ui.open("Inventory", "Point Of Sale", "/pharmacy/sale-order") || !ui.ready("Save")) return "";
        closeMimsBanner();
        ui.choose("so-store", 0, store);
        page.locator("main #so-mrn").fill(mrn);
        page.locator("main button[aria-label='Find patient']").first().click();
        for (int i = 0; i < 24 && ui.value("main #so-fn").isEmpty(); i++) ui.pause(500);
        ui.pause(2000);
        ui.pickSuggestion("main #so-name", item, code);
        Locator q = page.locator("#PSqty");
        q.click();
        q.pressSequentially("2");
        q.press("Enter");
        ui.pause(2500);
        return ui.act(ui.button("Save"), 40000);
    }

    /** Name, age and gender of a walk-in customer. */
    public void walkIn(String name, String years) {
        page.locator("main #ps-fn").fill(name);
        page.locator("main input[aria-label='Years']").fill(years);
        ui.choose("ps-gen", 0, "Female");
    }

    /** What the last {@link #saveAndRecord} sent to the server. */
    public String sent = "";

    public String saveAndRecord() {
        sent = "";
        java.util.function.Consumer<com.microsoft.playwright.Request> listen = r -> { if (r.url().contains("/api/pharmacy/sale/save")) sent = String.valueOf(r.postData()); };
        page.onRequest(listen);
        try { return save(); } finally { page.offRequest(listen); }
    }

    public String openPrescription() {
        String message = ui.act(ui.action("Doctor Prescription"), 5000);
        Locator d = page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Prescription Details"));
        if (d.count() == 0) return message.isEmpty() ? "" : "message: " + message;
        String text = PurchaseUi.clean(d.last().innerText());
        d.last().locator("button:text-is('Close')").last().click();
        ui.pause(900);
        return "dialog: " + text.substring(0, Math.min(90, text.length()));
    }

    public Locator tick(String label) { return page.getByLabel(label, new Page.GetByLabelOptions().setExact(true)).first(); }

    public String save() { closeMimsBanner(); return ui.act(ui.button("Save"), 40000); }

    public String drugLabel() { return ui.act(ui.action("Print Drug Label"), 5000); }

    // ---- Item Sale List --------------------------------------------------------------------------------------------------

    /** Point Of Sale &gt; Item Sale List, today, this store and MRN: the sale's row, or "" when it is not listed. */
    public String findInSaleList(String store, String mrn) {
        if (!ui.open("Inventory", "Point Of Sale", "/inventory/item-sale") || !ui.ready("Search")) return "";
        ui.choose("is-store", 0, store);
        page.locator("#is-mrn").fill(mrn);
        ui.searchList("/api/inventory/item-sale/sales");
        Locator row = page.locator("main table").first().locator("tbody tr").filter(new Locator.FilterOptions().setHasText(mrn));
        return row.count() == 0 ? "" : PurchaseUi.clean(row.first().innerText());
    }
    // ---- a quick sale, for the screens that need one -----------------------------------------------------------------------

    /** The MRN used by the last {@link #quickSale}, and the sale number the server gave ("" when it gave none). */
    public String saleMrn = "", saleNo = "";

    private boolean loadForSale(String mrn) {
        Outcome found = searchMrn(mrn);
        if (found == Outcome.MARK_VISIT_CONFIRM && yesToMarkVisit()) {
            chooseDepartmentWithDoctor("PHYSICIAN", 5);
            clickMarkVisit();
            if (!visitMarked()) { closeMarkVisit(); return false; }
            ui.pause(2500);
        } else if (found != Outcome.LOADED) { dismissConfirm(); return false; }
        if (!shows(mrn)) { closeMarkVisit(); return false; }     // left open, the window covers the menu
        saleMrn = mrn;
        return true;
    }

    /** Loads the MRN, or another test patient when that one's visit cannot be marked today; "" when none could be loaded. */
    public String loadAnyPatient(String store, String mrn) {
        saleMrn = "";
        if (loadForSale(mrn)) return saleMrn;
        reopen(store);
        List<String> others = new ArrayList<>();
        for (String name : new String[]{"Linda Carter", "Emma Watson", "Test User"}) others.addAll(candidateMrns(name));
        others.remove(mrn);
        for (int i = 0; i < Math.min(8, others.size()); i++) { reopen(store); if (loadForSale(others.get(i))) return saleMrn; }
        return "";
    }

    /** Saves a sale of one item (see {@link #saleMrn} and {@link #saleNo}); returns the message shown. */
    public String quickSale(String store, String mrn, String item, String code, String qty) {
        if (!navigateViaMenu()) return "Pharmacy Sale did not open";
        selectStore(store);
        if (loadAnyPatient(store, mrn).isEmpty()) return "No test patient could be loaded: " + lastMessage;
        if (ui.chosen("ps-payor").toLowerCase().contains("select")) ui.choose("ps-payor", 0, "SELFPAY");
        pickItem(item, code);
        if (enterQuantity(qty) == 0) return "The item was not added: " + lastMessage;
        return saveSale();
    }

    /** Saves a Credit In Bill sale of one item for exactly this MRN and payor; its charge is billed later in Billing &gt; OPD Bill. Returns the message shown. */
    public String saleTo(String store, String mrn, String payor, String item, String code, String qty) {
        if (!navigateViaMenu()) return "Pharmacy Sale did not open";
        selectStore(store);
        if (!loadForSale(mrn)) {
            // sometimes only the visit comes and the name stays empty: open the screen again and find the patient once more
            reopen(store);
            if (!loadForSale(mrn)) return "MRN " + mrn + " could not be loaded: " + (lastMessage.isEmpty() ? "the name stayed empty and no message was shown" : lastMessage);
        }
        if (!ui.chosen("ps-payor").contains(payor) && !ui.choose("ps-payor", 0, payor).contains(payor)) return "MRN " + mrn + " has no payor " + payor;
        pickItem(item, code);
        if (enterQuantity(qty) == 0) return "The item was not added: " + lastMessage;
        return saveSale();
    }

    /**
     * Retailer Pharmacy Sale &gt; Sale: sells one item for cash and takes the money in the Payment window, which makes a bill at once
     * (Pharmacysale itself only offers Credit In Bill here). The till must be open. Returns the message shown.
     */
    public String cashSale(String store, String mrn, String code, String qty) {
        saleNo = "";
        RetailerPharmacySale retailer = new RetailerPharmacySale(page);
        if (!retailer.open()) return "Retailer Pharmacy Sale did not open";
        retailer.selectStore(store);
        String typed = code.substring(0, code.length() - 1);
        int batches = 1;
        String batch = "";
        for (int i = 0; i < Math.min(12, batches) && retailer.totalCount() == 0; i++) {
            retailer.pickItem(false, typed, code);
            batches = retailer.openBatches().size();
            if (batches == 0) return "No batch is listed for " + code;
            batch = retailer.chooseBatch(i);
            if (!(number(ui.value("main #rs-mrp")) > 0)) continue;      // a batch without a selling price cannot be sold
            retailer.addLine(qty);
        }
        if (retailer.totalCount() == 0) return "No batch of " + code + " with a selling price could be added: " + retailer.lastMessage;
        System.out.println("PharmacySale: cash sale from batch " + batch);
        String sent = retailer.send(0, "Sale");
        if (!retailer.onSaleScreen() || lineCount() == 0) return "Pharmacy Sale did not open with the item: " + sent;
        closeMimsBanner();
        if (!loadForSale(mrn)) return "MRN " + mrn + " could not be loaded: " + lastMessage;
        if (ui.chosen("ps-payor").toLowerCase().contains("select")) ui.choose("ps-payor", 0, "SELFPAY");
        List<com.microsoft.playwright.Response> answers = new java.util.concurrent.CopyOnWriteArrayList<>();
        java.util.function.Consumer<com.microsoft.playwright.Response> listen = r -> { if (r.url().contains("/api/pharmacy/sale/save")) answers.add(r); };
        page.onResponse(listen);
        String toast;
        try {
            toast = save();
            SettlementPayment window = new SettlementPayment(page, ui);
            if (!window.opened()) return "The Payment window did not open: " + toast;
            window.chooseMode("Cash");
            String added = window.add();
            if (window.lines() == 0) { window.cancel(); return "The payment was not added: " + added; }
            toast = window.ok();
            ui.pause(3000);
        } finally { page.offResponse(listen); }
        for (com.microsoft.playwright.Response r : answers) try {
            String text = r.text();
            System.out.println("PharmacySale: cash sale -> " + r.status() + " " + text.substring(0, Math.min(400, text.length())));
            Matcher m = Pattern.compile("SALE\\d{6,}").matcher(text);
            if (m.find()) saleNo = m.group();
        } catch (Exception ignore) { }
        ui.closeOtherTabs();
        return toast;
    }

    /** Saves the sale on the screen and keeps its number in {@link #saleNo}; the report tab is closed. */
    public String saveSale() {
        saleNo = "";
        List<com.microsoft.playwright.Response> answers = new java.util.concurrent.CopyOnWriteArrayList<>();
        java.util.function.Consumer<com.microsoft.playwright.Response> listen = r -> { if (r.url().contains("/api/pharmacy/sale/save")) answers.add(r); };
        page.onResponse(listen);
        String toast;
        try { toast = save(); ui.pause(3000); } finally { page.offResponse(listen); }
        for (com.microsoft.playwright.Response r : answers) try {
            Matcher m = Pattern.compile("SALE\\d{6,}").matcher(r.text());
            if (m.find()) saleNo = m.group();
        } catch (Exception ignore) { }
        ui.closeOtherTabs();
        return toast;
    }
}
