package com.kpj.tests.Inventory_page.Others_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

import java.util.regex.Pattern;


/** Inventory &gt; Others &gt; Item Factorization Compounding on the new UI, now called Compounding / Repacking. SAVES REAL records: one is prepared (stock moves), one is cancelled. */
public class ItemFactorizationCompounding extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public ItemFactorizationCompounding() { super("Inventory_Others_Compounding - repacking"); }

    public static void main(String[] args) { ItemFactorizationCompounding t = new ItemFactorizationCompounding(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private static final String ROUTE = "/inventory/compounding";
    /** The items of the old script: the first is added, the second deducted. */
    private static final String ADDED = System.getProperty("compounding.code1", "PH10000006"), DEDUCTED = System.getProperty("compounding.code2", "PH90000098");

    private static final String TEMPLATE = "AUTOCMP", REPACK = "AUTORPK";

    private void steps() {
        meta("Inventory - Others - Compounding / repacking", "Inventory > Others > Compounding/Repacking (" + ROUTE + ")", "&#9888; Plan, approve, prepare and print ONE REAL compounding; a second plan is cancelled. The template it needs is created once.");
        s.start("Item Factorization Compounding", ROUTE);
        newPlan("Repacking", "#rl-src0");
        button("Send for Approval").click();
        ui.pause(1200);
        s.check("Send without a source item", "Store and Repacking only, Send for Approval", "Refused with a message about the source item", notice().toLowerCase().contains("source item"), notice());

        withoutTemplate();
        repackingTemplate();
        compoundingTemplate();
        String number = plan("");
        double[] before = {stock(product), stock(ingredient)};
        s.must("Open Approval", "Click the Approval tab", "The pending records are listed", tab("Approval"), PurchaseUi.clean(page.locator("main h2").first().innerText()));
        ui.choose("ca-store", 0, InventorySteps.MAIN);
        button("Search").click();
        ui.pause(2500);
        Locator mine = record(number);
        s.must("Select the record to approve", "Click " + number, "It waits for approval", mine.count() > 0, mine.count() > 0 ? PurchaseUi.clean(mine.first().innerText()) : number + " is not listed");
        mine.first().click();
        ui.pause(2000);
        button("Approve").click();
        ui.pause(4000);
        String blocked = s.dialogOpen() ? PurchaseUi.clean(s.dialog().innerText()) : notice();
        s.must("Approve, the source stock is deducted", "Click Approve", "It leaves the pending list without a message", record(number).count() == 0 && blocked.isEmpty(), blocked.isEmpty() ? record(number).count() + " pending row(s) of " + number : blocked);

        String row = find(number);
        s.must("The approval is kept", "Main Page, Search, look at " + number, "Its status is Approved", row.contains("Approved"), row);
        record(number).first().locator("button").filter(new Locator.FilterOptions().setHasText("Prepare")).first().click();
        ui.pause(3000);
        s.must("Click Prepare", "Click Prepare on " + number, "The record opens with the actual quantities", button("Complete").count() > 0 && page.locator("main input[id^='rc-ap']").count() > 0, PurchaseUi.clean(page.locator("main .txninfo").first().innerText()));
        button("Complete").click();
        ui.pause(5000);
        s.must("Complete, the pack is added to stock", "Keep the planned quantity, Complete", "A success message is shown and the status is Prepared", ok() && status().contains("Prepared"), notice() + " | " + status());

        double[] after = {stock(product), stock(ingredient)};
        s.check("The stock has moved", "Compare the stock of both items before Approve and after Complete", product + " goes up by 1 and " + ingredient + " goes down by 1",
                after[0] - before[0] == 1 && before[1] - after[1] == 1, product + " " + before[0] + " -> " + after[0] + ", " + ingredient + " " + before[1] + " -> " + after[1]);
        row = find(number);
        s.check("The prepared record is kept", "Main Page, Search, look at " + number, "Its status is Prepared", row.contains("Prepared"), row);
        s.selectAndVerify(record(number).first());
        paper("Print Worksheet", button("Print Worksheet"), number);
        button("Print Label").click();
        ui.pause(1500);
        s.must("Click Print Label", "Click Print Label", "The label popup opens", s.dialogOpen(), s.dialogOpen() ? PurchaseUi.clean(s.dialog().innerText()) : notice());
        ui.fill(page.locator("#cr-copies"), "1");
        paper("Print one label", s.dialog().locator("button").filter(new Locator.FilterOptions().setHasText("Print Label")).last(), number);

        String second = extra.isEmpty() ? plan("[Cancel] ") : extra;
        find(second);
        record(second).first().locator("button").filter(new Locator.FilterOptions().setHasText("Cancel")).first().click();
        ui.pause(1500);
        ui.fill(page.locator("#cr-reason"), "Automated test finished");
        s.dialog().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("Cancel Record|Confirm|OK|Yes", Pattern.CASE_INSENSITIVE))).last().click();
        ui.pause(3500);
        String said = notice();
        row = find(second);
        s.check("Cancel a record with a reason", "Cancel on " + second + ", reason, confirm", "Its status is Cancelled", row.contains("Cancelled"), said + " | " + row);
    }

    // ---- plan ----------------------------------------------------------------------------------------------------

    private void newPlan(String type, String field) {
        page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("(^|\\s)New\\s*$"))).first().click();
        ui.pause(2000);
        s.choose("Store", "cn-store", InventorySteps.MAIN);
        s.radio(type).click();
        ui.pause(1500);
        s.must("Select " + type, "Choose the transaction type " + type, "Its fields are shown", page.locator(field).count() > 0, page.locator(field).count() + " field(s)");
    }

    /** The form calls the template optional: a complete line without one is sent. */
    private void withoutTemplate() {
        String[] source = pick("Select the source item (deducted)", page.locator("button[aria-label='Select Source Item']").first(), DEDUCTED, true, "");
        String[] pack = pick("Select the finished pack item (added)", page.locator("button[aria-label='Select Finished Pack Item']").first(), ADDED, false, source[0]);
        s.enter("Qty to Repack", "#rl-qty0", quantity(pack));
        ui.pause(1200);
        extra = send();
        s.check("Send without a template", "Template (optional) left empty, everything else filled, Send for Approval", "It is sent, because the form says the template is optional", !extra.isEmpty(), notice() + " | " + status());
    }

    private String extra = "";

    private static String quantity(String[] pack) { return String.valueOf((long) Math.max(1, Math.ceil(num(pack[3])))); }

    private Locator listed(String code) { return page.locator("main table:visible tbody tr").filter(new Locator.FilterOptions().setHasText(code)); }

    /** Opens the Template tab and starts a new template of this type, unless it is there already. */
    private boolean newTemplate(String code, String name, String type) {
        s.must("Open Template", "Click the Template tab", "The templates are listed", tab("Template"), PurchaseUi.clean(page.locator("main h2").first().innerText()));
        if (listed(code).count() > 0) return false;
        button("New").click();
        ui.pause(1500);
        s.enter("Template Code", "#tp-code", code);
        s.enter("Template Name", "#tp-name", name);
        s.choose("Template store", "tp-store", InventorySteps.MAIN);
        s.radio(type).click();
        ui.pause(1000);
        ui.fill(page.locator("#tp-proc"), name);
        return true;
    }

    private Locator searchOf(String id) { return page.locator("#" + id).locator("xpath=following::button[1]"); }

    /** A repacking template: source item, quantity, pack item, Submit. */
    private void repackingTemplate() {
        if (!newTemplate(REPACK, "Automated repacking", "Repacking")) return;
        String[] source = pick("[Repacking template] Select the source item", searchOf("tl-src0"), DEDUCTED, true, "");
        String[] pack = pick("[Repacking template] Select the finished pack item", searchOf("tl-pk0"), ADDED, false, source[0]);
        s.enter("Template quantity", "#tl-q0", quantity(pack));
        button("Submit").click();
        ui.pause(4000);
        s.check("Submit a repacking template", "Code, name, store, Repacking, source item, quantity, pack item, Submit", "It is saved; a repacking has no Finished Product field", ok(), notice());
    }

    /** The compounding template of these tests: finished product, one ingredient, Submit. */
    private void compoundingTemplate() {
        if (newTemplate(TEMPLATE, "Automated compounding", "Compounding")) {
            String[] product = pick("[Template] Select the finished product (added)", searchOf("tp-prod"), ADDED, false, "");
            s.enter("Makes", "#tp-mk", quantity(product));
            s.enter("Shelf life (days)", "#tp-sl", "30");
            pick("[Template] Add the ingredient (deducted)", button("Add ingredient"), DEDUCTED, true, product[0]);
            s.enter("Ingredient quantity", "main table:visible tbody input[aria-label^='Quantity']", "1");
            button("Submit").click();
            ui.pause(4000);
            s.must("Submit the template", "Click Submit", "A success message is shown", ok(), notice());
        }
        s.must("The template is listed", "Look for " + TEMPLATE, "It is in the list", listed(TEMPLATE).count() > 0, listed(TEMPLATE).count() > 0 ? PurchaseUi.clean(listed(TEMPLATE).first().innerText()) : TEMPLATE + " is not listed");
    }

    /** Plans one compounding from the template and sends it; returns its transaction number. */
    private String plan(String p) {
        s.open(ROUTE);
        tab("Main Page");
        newPlan("Compounding", "#cp-prod");
        s.choose("Template", "cn-tpl", TEMPLATE);
        for (int i = 0; i < 20 && page.locator("#cp-prod").inputValue().contains("Select"); i++) ui.pause(500);
        ui.pause(2500);
        String product = page.locator("#cp-prod").inputValue(), total = page.locator("#cp-tot").inputValue(), expiry = page.locator("#cp-exp").inputValue();
        s.must(p + "The template fills the plan", "Look at the finished product, total and expiry", "All are filled", !product.isEmpty() && !product.contains("Select") && num(total) > 0 && !expiry.isEmpty(), product + ", total " + total + ", expiry " + expiry);
        s.enter("New Batch No", "#cp-bn", "AUTOB" + System.currentTimeMillis() % 1000000);
        ui.fill(page.locator("#cn-rm"), "Automated compounding");
        String filled = product + " " + page.locator("main").innerText() + " " + page.locator("main input").evaluateAll("all => all.map(e => e.value).join(' ')");
        this.product = this.ingredient = "";
        java.util.regex.Matcher codes = Pattern.compile("\\b[A-Z]{2,4}\\d{6,}\\b").matcher(filled);
        while (codes.find()) { if (this.product.isEmpty()) this.product = codes.group(); else if (this.ingredient.isEmpty() && !codes.group().equals(this.product)) this.ingredient = codes.group(); }
        String number = send();
        s.must(p + "Send for Approval", "Click Send for Approval", "A success message and a transaction number are shown", ok() && !number.isEmpty() && status().contains("Pending"), notice() + " | " + status());
        return number;
    }

    /** The items of the last plan. */
    private String product = "", ingredient = "";

    /** The stock of an item in the main store, read from the item search of a new, unsaved plan. */
    private double stock(String code) {
        s.open(ROUTE);
        tab("Main Page");
        button("New").click();
        ui.pause(1500);
        ui.choose("cn-store", 0, InventorySteps.MAIN);
        s.radio("Repacking").click();
        ui.pause(1200);
        page.locator("button[aria-label='Select Source Item']").first().click();
        ui.pause(1000);
        s.dialog().locator("input").first().fill(code);
        s.dialogButton("Search").click();
        ui.pause(2500);
        Locator row = s.dialog().locator("tbody tr").filter(new Locator.FilterOptions().setHasText(code));
        double left = code.isEmpty() || row.count() == 0 ? Double.NaN : num(row.first().locator("td").nth(4).innerText());
        page.keyboard().press("Escape");
        ui.pause(800);
        return left;
    }

    /** Clicks Send for Approval; returns the transaction number, "" when it was not sent. */
    private String send() {
        button("Send for Approval").click();
        ui.pause(4500);
        java.util.regex.Matcher m = Pattern.compile("Transaction Number:\\s*(\\S+)").matcher(status());
        return m.find() && !m.group(1).startsWith("Generated") ? m.group(1) : "";
    }

    /** Picks the item by code, else the first usable one of the search; returns code, name, uom, item size, stock. */
    private String[] pick(String name, Locator open, String code, boolean needStock, String not) {
        open.click();
        ui.pause(1200);
        String[] found = null;
        for (String term : new String[]{code, "Panadol", "tab", "a"}) {
            s.dialog().locator("input").first().fill(term);
            s.dialogButton("Search").click();
            ui.pause(2500);
            Locator rows = s.dialog().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("td:nth-child(5)")));
            for (int i = 0; i < Math.min(rows.count(), 40) && found == null; i++) {
                String[] c = rows.nth(i).locator("td").allInnerTexts().stream().map(PurchaseUi::clean).toArray(String[]::new);
                if (c[0].equals(not) || num(c[3]) <= 0 || needStock && num(c[4]) < 20) continue;
                found = c;
                rows.nth(i).click();
            }
            if (found != null) break;
        }
        ui.pause(2500);
        s.must(name, "Search " + code + " (or the first usable item), click it", "The item is on the line", found != null && !s.dialogOpen(), found == null ? "No usable item was found" : String.join(" | ", found));
        return found;
    }

    private static double num(String t) { String n = t.replace(",", "").replaceFirst("^[^0-9.-]*(-?[0-9.]*).*$", "$1"); try { return Double.parseDouble(n); } catch (Exception e) { return 0; } }

    // ---- screen ---------------------------------------------------------------------------------------------------

    private Locator button(String text) { return page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("(^|\\s)" + text + "(\\s|$)"))).last(); }

    private boolean tab(String text) {
        page.locator("main [role=tablist] button").filter(new Locator.FilterOptions().setHasText(text)).first().click();
        ui.pause(1000);
        // leaving a filled plan asks "Discard this plan?"
        if (s.dialogOpen() && s.dialogButton("Discard").count() > 0) s.dialogButton("Discard").click();
        ui.pause(2000);
        return page.locator("main [role=tablist] button.on, main [role=tablist] button[aria-selected=true]").filter(new Locator.FilterOptions().setHasText(text)).count() > 0;
    }

    /** The worksheet and the label are written into a new window; it has to show the record's number. */
    private void paper(String name, Locator print, String number) {
        int tabs = page.context().pages().size();
        print.click();
        for (int i = 0; i < 20 && page.context().pages().size() == tabs; i++) ui.pause(500);
        ui.pause(1500);
        String text = "";
        if (page.context().pages().size() > tabs)
            try { text = PurchaseUi.clean(page.context().pages().get(page.context().pages().size() - 1).locator("body").innerText()); } catch (Exception e) { text = PurchaseUi.firstLine(e); }
        s.check(name, "Click " + name, "A print window opens and shows " + number, text.contains(number), text.isEmpty() ? "No print window. " + notice() : text.substring(0, Math.min(300, text.length())));
        ui.closeOtherTabs();
    }

    private String notice() { return page.locator("main .notice:visible").count() == 0 ? "" : PurchaseUi.clean(page.locator("main .notice:visible").first().innerText()); }

    private boolean ok() { return page.locator("main .notice.ok:visible").count() > 0; }

    private String status() { return PurchaseUi.clean(page.locator("main .txninfo").first().innerText()); }

    private Locator record(String number) { return s.rows(0).filter(new Locator.FilterOptions().setHasText(number)); }

    /** Main Page, main store, Search; returns the row of the record. */
    private String find(String number) {
        tab("Main Page");
        ui.choose("cr-store", 0, InventorySteps.MAIN);
        button("Search").click();
        ui.pause(3000);
        return record(number).count() == 0 ? number + " is not listed" : PurchaseUi.clean(record(number).first().innerText());
    }
}
