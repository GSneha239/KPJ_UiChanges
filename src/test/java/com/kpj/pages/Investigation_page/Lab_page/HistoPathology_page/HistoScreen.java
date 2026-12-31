package com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.pages.SidebarMenu;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.SelectOption;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** A screen of Investigation, Lab, Histopathology: a filter, the List of Orders and the Test Details of the selected order. */
public class HistoScreen extends BillingPageScreen {

    /** Only these patients, and patients with "Test" in their name, are used for saving. No other patient's record is ever changed. */
    private static final String OWN = System.getProperty("histo.mrn", "");
    private static final List<String> OWN_MRNS = List.of((OWN.isEmpty() ? "PRN-01-1340445,PRN-01-1340454,PRN-01-1340455" : OWN).split(","));
    public static final String SUB_GROUP = System.getProperty("histo.subgroup", "Lab-Histopathology");

    /** What the last search listed. */
    public final List<JsonObject> orders = new ArrayList<>(), tests = new ArrayList<>();
    private final String path;

    public HistoScreen(Page page, String name, String path) {
        super(page, "Investigation", "Lab -> Histopathology", name, path);
        this.path = path;
    }

    @Override
    public boolean navigateViaMenu() {
        problems.clear();
        try {
            SidebarMenu.expand(page, "Investigation", "Lab");
            SidebarMenu.open(page, "Lab", "Histopathology", path);
        } catch (Exception e) {
            System.out.println("HistoScreen.navigateViaMenu: " + e.getMessage());
            problems.add("\"" + name + "\" is not listed under Investigation -> Lab -> Histopathology for this login");
            return false;
        }
        for (int i = 0; i < 60 && !onScreen() && !accessDenied(); i++) page.waitForTimeout(250);
        page.waitForTimeout(2500);
        waitLoaded(30);
        return onScreen();
    }

    // ---- filters --------------------------------------------------------------------------------

    /** Selects a value in a normal dropdown; the first real value for "". What was selected, "" when there is nothing to select. */
    public String pickIn(Locator list, String text, String what) {
        try {
            List<String> options = list.locator("option").allInnerTexts();
            for (int i = 0; i < options.size(); i++) {
                String option = options.get(i).trim();
                if (text.isEmpty() ? option.isEmpty() || option.matches("(?i)-*\\s*(select|all)\\s*-*") : !option.equalsIgnoreCase(text)) continue;
                list.selectOption(new SelectOption().setIndex(i), new Locator.SelectOptionOptions().setTimeout(8000));
                page.waitForTimeout(500);
                return option;
            }
        } catch (Exception e) { System.out.println("HistoScreen.pickIn " + what + ": " + e.getMessage()); }
        if (!text.isEmpty()) problems.add(what + " \"" + text + "\" could not be selected");
        return "";
    }

    public String pickIn(String id, String text, String what) { return pickIn(page.locator("#" + id), text, what); }

    /** Enters the time of the date range: the whole day. */
    public String wholeDay(String fromId, String toId) {
        enter(fromId, "00:00", "From Time");
        enter(toId, "23:59", "To Time");
        return "00:00 to 23:59";
    }

    // ---- lists ----------------------------------------------------------------------------------

    /** Does something that asks the server for records and returns the answer, or null when nothing was asked. {@code list}: the end of the address; an open List of Orders is asked for separately. */
    private JsonElement answer(String list, Runnable action) {
        List<Response> answers = new ArrayList<>();
        Consumer<Response> listen = r -> { if (r.url().contains("/api/investigation/") && r.url().replaceAll("\\?.*", "").matches(".*/(" + list + ")")) answers.add(r); };
        request = "";
        page.onResponse(listen);
        try {
            action.run();
            for (int i = 0; i < 160 && answers.isEmpty() && (i < 24 || message().count() == 0); i++) page.waitForTimeout(250);
            if (answers.isEmpty()) return null;
            Response got = answers.get(0);
            request = String.valueOf(got.request().postData());
            if (got.status() >= 400) { problems.add("the server answered with an error (" + got.status() + ")"); return null; }
            return JsonParser.parseString(got.text());
        } catch (RuntimeException e) {
            System.out.println("HistoScreen.answer: " + e.getMessage());
            problems.add("the list could not be read");
            return null;
        } finally {
            page.offResponse(listen);
            page.waitForTimeout(700);
            if (message().count() > 0) keepMessage();
            waitLoaded(30);
        }
    }

    private static void fill(List<JsonObject> list, JsonElement from) {
        list.clear();
        if (from != null && from.isJsonArray()) for (JsonElement e : (JsonArray) from) if (e.isJsonObject()) list.add(e.getAsJsonObject());
    }

    /** Clicks Search and reads the orders and the tests; false when the search was not sent or was not answered. */
    public boolean searchOrders() {
        orders.clear();
        tests.clear();
        JsonElement all = answer("search|tests", () -> tap("Search"));
        if (all == null) return false;
        if (all.isJsonArray()) fill(tests, all);
        else { fill(orders, all.getAsJsonObject().get("orders")); fill(tests, all.getAsJsonObject().get("tests")); }
        return true;
    }

    /** Opens the List of Orders of a screen that keeps it closed at first. */
    public void openOrders() {
        Locator toggle = page.locator("main button.toggle").first();
        if ("true".equals(toggle.getAttribute("aria-expanded"))) return;
        fill(orders, answer("orders", () -> toggle.click(new Locator.ClickOptions().setTimeout(8000))));
    }

    /** A value of a record, whatever the capital letters of its name are. */
    public static String val(JsonObject record, String key) {
        for (String k : record.keySet()) if (k.equalsIgnoreCase(key)) return of(record, k);
        return "";
    }

    public static boolean own(JsonObject record) {
        return OWN_MRNS.contains(val(record, "mrno")) || (OWN.isEmpty() && val(record, "patientname").matches("(?i).*\\btest\\b.*"));
    }

    /** The listed orders of our own test patients. */
    public List<JsonObject> ownOrders() { return orders.stream().filter(HistoScreen::own).toList(); }

    public static String describe(JsonObject order) { return "Order No " + val(order, "orderno") + ", MRN " + val(order, "mrno") + ", " + val(order, "patientname"); }

    private Locator searchIn(boolean ofOrders) {
        return page.locator(ofOrders ? "main input[aria-label='Search the orders'], main input[aria-label='Search the List of Orders']" : "main input[aria-label='Search the tests'], main input[aria-label='Search the Test Details']").first();
    }

    protected Locator orderRow() { return page.locator("main ag-grid-angular").first().locator(".ag-row:visible").first(); }

    /** The Test Details are the last table of the screen. */
    protected Locator testRow() { return page.locator("main ag-grid-angular").last().locator(".ag-row:visible").first(); }

    /** Finds the order in the List of Orders and selects it; the number of its tests in Test Details. */
    public int selectOrder(JsonObject order) {
        fresh();
        try {
            searchIn(true).fill(val(order, "orderno"));
            page.waitForTimeout(900);
            fill(tests, answer("tests|order-tests", () -> orderRow().locator(".ag-cell").first().click(new Locator.ClickOptions().setTimeout(8000))));
        } catch (Exception e) { problems.add("the order could not be selected in the List of Orders"); }
        return tests.size();
    }

    /** Selects the first test in Test Details. */
    public boolean selectTest() {
        try {
            Locator tick = testRow().locator(".ag-checkbox-input");
            if (tick.count() > 0) tick.first().check(new Locator.CheckOptions().setForce(true).setTimeout(8000));
            else testRow().locator(".ag-cell").first().click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(600);
            return true;
        } catch (Exception e) { problems.add("the test could not be selected in Test Details"); return false; }
    }

    // ---- windows --------------------------------------------------------------------------------

    /** Waits for the window of a button that was just clicked. */
    public boolean windowOpens() {
        for (int i = 0; i < 40 && windowText().isEmpty() && message().count() == 0; i++) page.waitForTimeout(250);
        page.waitForTimeout(900);
        if (windowText().isEmpty() && message().count() > 0) keepMessage();
        return !windowText().isEmpty();
    }

    /** Waits for the answer to a save. The list is searched again at the same time, so "No records found" may be shown next to it. */
    public String saveAnswer(String button) {
        fresh();
        for (int i = 0; i < 40 && message().count() > 0; i++) page.waitForTimeout(250);
        if (!click(dialogButton(button), button)) return "";
        for (int i = 0; i < 100; i++) {
            if (windowText().toLowerCase().contains("do you want to continue")) click(dialogButton("Yes"), "Yes");
            for (String said : page.locator(".toast:visible").allInnerTexts()) {
                String text = said.replaceAll("\\s+", " ").trim();
                if (text.isEmpty() || text.matches("(?i).*no records? found.*")) continue;
                lastToast = text;
                toastPng = page.screenshot();
                return text;
            }
            page.waitForTimeout(200);
        }
        problems.add("no message appeared after clicking " + button);
        return "";
    }

    /** Closes the tabs that a save opened for its report; how many there were. */
    public int closeOtherTabs() {
        page.waitForTimeout(2500);
        int closed = 0;
        for (Page tab : List.copyOf(page.context().pages())) if (tab != page) try { tab.close(); closed++; } catch (Exception e) { System.out.println("closeOtherTabs: " + e.getMessage()); }
        page.bringToFront();
        return closed;
    }
}
