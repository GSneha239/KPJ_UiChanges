package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Pattern;

/**
 * Inventory &gt; Point Of Sale &gt; Pharmacy Settlement &gt; Company (the old Payment Settlement &gt; Payor) in the new nHIS UI.
 * {@link PaymentSettlementPayor} keeps the old screen, which the Billing scripts still use.
 */
public class PharmacyCompanySettlement extends BasePage {

    public static final String ROUTE = "/billing/pharmacy-company-settlement";
    private static final String BILL = "input[aria-label^='Select bill ']", DEPOSIT = "input[aria-label^='Select deposit ']";

    public final PurchaseUi ui;

    public PharmacyCompanySettlement(Page page) { super(page); this.ui = new PurchaseUi(page); }

    /** Inventory &gt; Point Of Sale &gt; Pharmacy Settlement &gt; Company. */
    public boolean open() {
        boolean ready = ui.openNested(ROUTE, "Inventory", "Point Of Sale", "Pharmacy Settlement") && ui.ready("Settle bill");
        ui.pause(2000);
        return ready;
    }

    /** The payors come from the server: types in the list's own search box and picks the exact name, else the first hit. */
    public String choosePayor(String name) {
        try {
            page.locator("p-select:has(#cs-payor)").first().click();
            Locator box = page.locator(".p-select-overlay input:visible").first();
            box.waitFor(new Locator.WaitForOptions().setTimeout(8000));
            box.pressSequentially(name, new Locator.PressSequentiallyOptions().setDelay(60));
            Locator hits = ui.options().filter(new Locator.FilterOptions().setHasText(name));
            hits.first().waitFor(new Locator.WaitForOptions().setTimeout(20000));
            ui.pause(1200);
            Locator exact = ui.options().filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + name.replaceAll("([\\\\^$.|?*+()\\[\\]{}])", "\\\\$1") + "\\s*$")));
            (exact.count() > 0 ? exact : hits).first().click();
            ui.pause(1000);
        } catch (Exception e) {
            System.out.println("PharmacyCompanySettlement: payor - " + PurchaseUi.firstLine(e));
            page.keyboard().press("Escape");
            ui.pause(500);
        }
        return ui.chosen("cs-payor");
    }

    /** Clicks Search and waits for the bills; returns their number. */
    public int search() {
        ui.searchStatus = 0;
        try {
            ui.searchStatus = page.waitForResponse(r -> r.url().contains("/company-settlement/bills"), new Page.WaitForResponseOptions().setTimeout(60000), () -> ui.button("Search").click()).status();
        } catch (Exception e) { System.out.println("PharmacyCompanySettlement: Search - " + PurchaseUi.firstLine(e)); }
        ui.pause(3000);
        return heading("List of bills");
    }

    /** The number beside "List of bills" / "Pending deposit - receipt". */
    public int heading(String title) {
        java.util.regex.Matcher m = Pattern.compile("(\\d[\\d,]*)\\s*$").matcher(PurchaseUi.clean(page.locator("main h2, main h3, main h4").filter(new Locator.FilterOptions().setHasText(title)).first().innerText()));
        return m.find() ? Integer.parseInt(m.group(1).replace(",", "")) : 0;
    }

    /** The bill grid only keeps the columns in view: "Select" is at its left end, "Amount to be settled" at its right end. */
    private void side(boolean right) {
        Object moved = page.evaluate("right => { let moved = false; for (const g of document.querySelectorAll('main ag-grid-angular')) {"
                + " if (!g.querySelector(\"input[aria-label^='Select bill '], input[aria-label^='Amount to be settled for bill ']\")) continue;"
                + " for (const v of g.querySelectorAll('.ag-grid-viewport, .ag-center-cols-viewport')) { const to = right ? v.scrollWidth - v.clientWidth : 0;"
                + " if (Math.abs(v.scrollLeft - to) > 2) { v.scrollLeft = to; moved = true; } } } return moved; }", right);
        if (Boolean.TRUE.equals(moved)) ui.pause(1200);
    }

    public Locator bills() { side(false); return page.locator("main " + BILL); }

    public Locator deposits() { return page.locator("main " + DEPOSIT); }

    public static String nameOf(Locator box) { return String.valueOf(box.getAttribute("aria-label")).replaceFirst("^Select (bill|deposit) ", "").trim(); }

    public void tick(Locator box, boolean on) { box.setChecked(on, new Locator.SetCheckedOptions().setTimeout(8000)); ui.pause(1000); }

    /** The box "Amount to be settled" of a bill. */
    public Locator amountBox(String bill) { side(true); return page.locator("main input[aria-label='Amount to be settled for bill " + bill + "']").first(); }

    public String amount(String bill) { Locator b = amountBox(bill); b.scrollIntoViewIfNeeded(); return b.inputValue(); }

    /** Types an amount and leaves the box; returns the message shown. */
    public String typeAmount(String bill, String value) {
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(500);
        Locator b = amountBox(bill);
        b.scrollIntoViewIfNeeded();
        b.fill(value);
        b.press("Tab");
        ui.pause(1000);
        return ui.toastNow();
    }

    /** The figure beside a caption at the foot of a list: "Amount to be settled" or "Total amount for allocation". */
    public String total(String caption) {
        Locator f = page.locator("main div:has(> span:text-is('" + caption + "')) > strong").first();
        return f.count() == 0 ? "" : PurchaseUi.clean(f.innerText());
    }

    public int filterBills(String text) { page.locator("main input[aria-label='Filter bill no.']").fill(text); ui.pause(1500); return bills().count(); }

    public int filterDeposits(String text) { page.locator("main input[aria-label='Filter payment no.']").fill(text); ui.pause(1500); return deposits().count(); }

    public String settle() { return ui.act(ui.button("Settle bill"), 5000); }

    public Locator paymentWindow() { return page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Payment")).last(); }

    /** Closes a popup without saving. */
    public void closePopup() {
        Locator close = page.locator("[role=dialog]:visible button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*(Close|Cancel|Back)\\s*$", Pattern.CASE_INSENSITIVE)));
        if (close.count() > 0) close.last().click(); else page.keyboard().press("Escape");
        ui.pause(1200);
        if (page.locator("[role=dialog]:visible").count() > 0) { page.keyboard().press("Escape"); ui.pause(800); }
    }

    public boolean openTab(String name) {
        Locator tab = page.locator("main [role=tab]").filter(new Locator.FilterOptions().setHasText(name)).first();
        tab.click();
        ui.pause(2500);
        return "true".equals(tab.getAttribute("aria-selected"));
    }
}
