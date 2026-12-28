package com.kpj.tests.Inventory_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

import java.util.LinkedHashMap;
import java.util.Map;

/** Inventory &gt; Inventory Dashboard on the new UI. SAVES ONE REAL purchase request and checks that the dashboard counts it. */
public class InventoryDashboard extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public InventoryDashboard() { super("Inventory_Dashboard"); }

    public static void main(String[] args) { InventoryDashboard t = new InventoryDashboard(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private static final String ROUTE = "/inventory/inventory-dashboard", CENTRAL = InventorySteps.CENTRAL;
    private String request = "";

    private void steps() {
        meta("Inventory Dashboard", "Inventory > Inventory Dashboard (" + ROUTE + ")", "&#9888; Filters, 11 counters and card navigation; SAVES ONE REAL purchase request and checks the counters.");
        final java.util.List<String> failed = new java.util.concurrent.CopyOnWriteArrayList<>();
        page.onResponse(r -> { if (r.url().contains("/api/") && r.url().contains("dashboard") && r.status() >= 400) failed.add(r.status() + " " + r.url().replaceFirst("^https?://[^/]+", "")); });
        s.start("Inventory Dashboard", ROUTE);
        ui.pause(2500);

        Map<String, Integer> open = shown();
        s.check("Three cards with 11 counters load on open", "Open the dashboard, do not click Search", "3 cards, 11 counters, each with a number",
                page.locator("main button.dcard:visible").count() == 3 && open.size() == 11, page.locator("main button.dcard:visible").count() + " cards; " + open);
        counts("", 0);
        s.check("Search with the default filters", "All stores, today, Search", "The server answers", request.startsWith("200"), request + " " + shown());

        Map<String, Integer> main = counts(InventorySteps.MAIN, 12);
        s.check("Store filter and one year range", InventorySteps.MAIN + ", 12 months, Search", "The store is sent and the counters show data", request.startsWith("200") && request.matches(".*storeId=\\d+.*") && total(main) > 0, request + " " + main);
        Map<String, Integer> central = counts(CENTRAL, 12);
        s.check("The counters follow the store", CENTRAL + ", same dates", "They differ from " + InventorySteps.MAIN, !central.equals(main), CENTRAL + " " + central);
        Map<String, Integer> all = counts("", 12);
        String asked = request + ", Store shows \"" + ui.chosen("id-store") + "\"";
        StringBuilder lower = new StringBuilder();
        for (Map.Entry<String, Integer> e : main.entrySet()) if (all.getOrDefault(e.getKey(), 0) < e.getValue()) lower.append(e.getKey()).append(' ').append(all.get(e.getKey())).append(" < ").append(e.getValue()).append("; ");
        s.check("All stores are not less than one store", "Clear Store, same dates", "No counter is lower than for " + InventorySteps.MAIN, lower.length() == 0, (lower.length() == 0 ? "All stores " + all : lower.toString()) + " | " + asked);

        ui.pickDate("id-from", InventorySteps.today().format(InventorySteps.DAY));
        ui.pickDate("id-to", InventorySteps.today().minusDays(3).format(InventorySteps.DAY));
        s.refused("From date after To date", "Search", "from date");

        card("Purchase Request", "/inventory/purchase-request");
        card("Purchase Order", "/inventory/purchase-order");
        card("Good Receive Note", "/inventory/grn");

        s.open(ROUTE);
        Map<String, Integer> yearBefore = counts(InventorySteps.MAIN, 12), before = counts(InventorySteps.MAIN, 0);
        savePurchaseRequest();
        // the list of purchase requests shows what the dashboard should count
        s.open("/inventory/purchase-request");
        s.clickSearch();
        String listed = s.rows(0).count() + " request(s) in the list, first: " + (s.rows(0).count() == 0 ? "" : PurchaseUi.clean(s.rows(0).first().innerText())) + "; " + s.lastSearch;
        s.open(ROUTE);
        Map<String, Integer> yearAfter = counts(InventorySteps.MAIN, 12), after = counts(InventorySteps.MAIN, 0);
        s.check("The new purchase request is counted", InventorySteps.MAIN + ", today, Search", "One of the purchase request counters goes up", requests(after) > requests(before),
                "Today: before " + requests(before) + ", after " + requests(after) + "; 12 months: before " + requests(yearBefore) + ", after " + requests(yearAfter) + "; " + listed);
        s.check("No failed dashboard request", "Look at every answer of the dashboard", "None is an error", failed.isEmpty(), failed.isEmpty() ? "None" : failed.toString());
    }

    /** Saves one purchase request with the flow of the Purchase Request test. */
    private void savePurchaseRequest() {
        com.kpj.pages.Inventory_page.Purchase_page.PurchaseRequest pr = new com.kpj.pages.Inventory_page.Purchase_page.PurchaseRequest(page);
        s.must("Open Purchase Request", "Open /inventory/purchase-request", "The list is shown", s.open("/inventory/purchase-request"), page.url());
        pr.clickNew();
        s.must("New purchase request", "Click New", "The form opens", pr.newClicked(), page.url());
        s.must("Select the store", InventorySteps.MAIN, "It is selected", pr.selectStore().contains(InventorySteps.MAIN), "Store " + ui.chosen("pr-store"));
        pr.clickGetItems();
        pr.selectPickerStore();
        pr.clickSearchAndVerifyRows();
        String item = pr.tickFirstItemInPicker();
        boolean ticked = pr.pickerItemTicked();
        String added = pr.clickOkInPicker();
        s.must("Add an item", "Get items, Search, tick the first item, OK", "The item is on the form", ticked && pr.pickerOkClicked(), item + " | " + added);
        String line = pr.enterPrQuantityUnitPriceAmount("10", "5.00", "50.00") + " | " + pr.selectPrType() + " | " + pr.enterDeliveryLeadTime("7") + " | " + pr.selectDeliveryPlace() + " | " + pr.enterRemarkAndRequester();
        String toast = pr.saveAndGetToast();
        s.must("Save the purchase request", "Quantity 10, price 5.00, PR type, lead time 7, delivery place, remark, Save", "A success message is shown", PurchaseUi.isSuccess(toast), (toast.isEmpty() ? "No message. " + pr.lastSaveDiagnostics : toast) + " || " + line);
    }

    /** Sets the filters, clicks Search and reads the counters; "" clears the store, 0 months means today only. */
    private Map<String, Integer> counts(String store, int months) {
        if (store.isEmpty()) {
            Locator clear = page.locator("#id-store").locator("xpath=ancestor-or-self::p-select").locator("[data-pc-section=clearicon], .p-select-clear-icon");
            if (clear.count() > 0) { clear.first().click(); ui.pause(600); }
        } else ui.choose("id-store", 0, store);
        ui.pickDate("id-from", InventorySteps.today().minusMonths(months).format(InventorySteps.DAY));
        ui.pickDate("id-to", InventorySteps.today().format(InventorySteps.DAY));
        request = "";
        try {
            com.microsoft.playwright.Response r = page.waitForResponse(x -> x.url().contains("/inventory-dashboard/counts"), () -> ui.button("Search").click());
            request = r.status() + " " + r.url().replaceFirst("^https?://[^/]+", "");
        } catch (Exception e) { request = "no answer: " + PurchaseUi.firstLine(e); }
        ui.pause(1500);
        return shown();
    }

    /** The counters as the cards show them. */
    private Map<String, Integer> shown() {
        Map<String, Integer> out = new LinkedHashMap<>();
        Locator bars = page.locator("main button.dcard .hb");
        for (int i = 0; i < bars.count(); i++) {
            String n = PurchaseUi.clean(bars.nth(i).locator("b").first().innerText()).replace(",", "");
            if (n.matches("\\d+")) out.put(PurchaseUi.clean(bars.nth(i).locator(".l").first().innerText()), Integer.parseInt(n));
        }
        return out;
    }

    private static int total(Map<String, Integer> c) { return c.values().stream().mapToInt(Integer::intValue).sum(); }

    /** All purchase requests of the first card, whatever their status. */
    private static int requests(Map<String, Integer> c) {
        return c.getOrDefault("Approved", 0) + c.getOrDefault("Rejected", 0) + c.getOrDefault("PR Authorized Pending", 0) + c.getOrDefault("PR Approval Pending", 0);
    }

    private void card(String title, String route) {
        s.open(ROUTE);
        page.locator("main button.dcard:visible").filter(new Locator.FilterOptions().setHasText(title)).first().click();
        for (int i = 0; i < 30 && !page.url().contains(route); i++) ui.pause(500);
        s.check("Card " + title, "Click the " + title + " card", "Its list opens", page.url().contains(route), page.url());
    }
}
