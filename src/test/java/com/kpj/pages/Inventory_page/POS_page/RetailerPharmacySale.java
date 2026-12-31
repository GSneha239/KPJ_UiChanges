package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Inventory &gt; Point Of Sale &gt; Retailer Pharmacy Sale in the new nHIS UI: items per salesman number, sent on to Pharmacy Sale. */
public class RetailerPharmacySale extends BasePage {

    public static final String ROUTE = "/pharmacy/retailer-sale";
    private static final String ITEMS = "main table[aria-label='List of items']", TOTALS = "main table[aria-label='Totals per salesman number']";

    public final PurchaseUi ui;
    public String lastMessage = "";

    public RetailerPharmacySale(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public boolean open() {
        boolean ok = ui.open("Inventory", "Point Of Sale", ROUTE);
        try { page.locator("#rs-code").waitFor(new Locator.WaitForOptions().setTimeout(20000)); } catch (Exception e) { return false; }
        ui.pause(1500);
        return ok;
    }

    public String selectStore(String store) { return ui.choose("rs-store", 0, store); }

    /** Enter in a box; returns the message shown. */
    public String enterIn(String css) {
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(500);
        page.locator(css).first().press("Enter");
        for (int i = 0; i < 8; i++) { ui.pause(400); if (!ui.toastNow().isEmpty()) break; }
        return ui.toastNow();
    }

    /** Types in Item Code (or Item Name) and picks the suggestion; returns the suggestion. */
    public String pickItem(boolean byName, String text, String wanted) { return ui.pickSuggestion(byName ? "main #rs-name" : "main #rs-code", text, wanted); }

    private Locator batchRows() {
        return page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Batch")).last().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("td:nth-child(3)")));
    }

    /** Enter in Item Code: the batches of the Batch List popup. */
    public List<String> openBatches() {
        page.locator("main #rs-code").press("Enter");
        for (int i = 0; i < 30 && batchRows().count() == 0; i++) ui.pause(500);
        List<String> out = new ArrayList<>();
        for (String t : batchRows().allInnerTexts()) out.add(PurchaseUi.clean(t));
        return out;
    }

    /** Clicks a batch; returns the batch code filled in. */
    public String chooseBatch(int index) {
        batchRows().nth(index).click();
        for (int i = 0; i < 16 && ui.value("main #rs-batch").isEmpty(); i++) ui.pause(500);
        ui.pause(700);
        return ui.value("main #rs-batch");
    }

    /** Quantity, Enter, Free Qty Enter; returns the number of item lines afterwards. */
    public int addLine(String qty) {
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(500);
        int before = lineCount();
        Locator q = page.locator("main #rs-qty");
        q.fill(qty);
        q.press("Enter");
        ui.pause(700);
        page.locator("main #rs-free").press("Enter");
        for (int i = 0; i < 12 && lineCount() == before && ui.toastNow().isEmpty(); i++) ui.pause(500);
        lastMessage = ui.toastNow();
        ui.pause(700);
        return lineCount();
    }

    private Locator lines() { return page.locator(ITEMS + " tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("button[aria-label='Delete line']"))); }

    public int lineCount() { return lines().count(); }

    private Locator totals() { return page.locator(TOTALS + " tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("button[aria-label='Delete total']"))); }

    public int totalCount() { return totals().count(); }

    private String cell(String table, Locator row, String head) {
        List<String> heads = page.locator(table + " thead th").allInnerTexts();
        for (int i = 0; i < heads.size(); i++) if (PurchaseUi.clean(heads.get(i)).toLowerCase().startsWith(head.toLowerCase())) return PurchaseUi.clean(row.locator("td").nth(i).innerText());
        return "";
    }

    /** The MRP of a line, as shown. */
    public String mrp(int line) { return cell(ITEMS, lines().nth(line), "MRP"); }

    /** The Net Amount of a total row, as shown. */
    public String net(int index) { return index < totalCount() ? cell(TOTALS, totals().nth(index), "Net Amount") : ""; }

    public String totalsText() { return PurchaseUi.clean(String.join(" // ", totals().allInnerTexts())); }

    /** Changes a line's quantity and leaves the box; returns the message shown. */
    public String changeQuantity(int line, String qty) { return change(lines().nth(line).locator("input[aria-label^='Quantity of']"), qty); }

    public String quantity(int line) { return lines().nth(line).locator("input[aria-label^='Quantity of']").inputValue(); }

    public String changeSalesman(int line, String number) { return change(lines().nth(line).locator("input[aria-label^='Salesman number of']"), number); }

    public String salesman(int line) { return lines().nth(line).locator("input[aria-label^='Salesman number of']").inputValue(); }

    private String change(Locator box, String value) {
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(500);
        box.fill(value);
        box.press("Tab");
        ui.pause(1000);
        return ui.toastNow();
    }

    public int deleteLine(int line) { lines().nth(line).locator("button[aria-label='Delete line']").click(); answer(); return lineCount(); }

    public int deleteTotal(int row) { totals().nth(row).locator("button[aria-label='Delete total']").click(); answer(); return totalCount(); }

    private void answer() { ui.pause(1000); if (ui.confirmYes().count() > 0) { ui.confirmYes().click(); ui.pause(900); } }

    /** Clicks Sale or External Sale of a total; returns the message shown (Pharmacy Sale opens when it worked). */
    public String send(int row, String button) {
        String message = ui.act(totals().nth(row).locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + button + "\\s*$"))).first(), 4000);
        for (int i = 0; i < 16 && !onSaleScreen(); i++) ui.pause(500);
        ui.pause(2500);
        return message;
    }

    public boolean onSaleScreen() { return page.url().contains("/pharmacy/sale"); }

}
