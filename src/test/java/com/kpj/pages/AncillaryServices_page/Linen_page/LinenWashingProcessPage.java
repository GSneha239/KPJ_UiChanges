package com.kpj.pages.AncillaryServices_page.Linen_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Ancillary Services &gt; Linen &gt; <b>Linen Washing Process</b> in the redesigned application: From / To Date, Search, header and details AG
 * grids, New; the form has native selects, two autocomplete item boxes, Quantity (Enter adds), the Current Schedule table, Save and Back.
 * Inspected on L2 23/12/2026 without saving.
 */
public class LinenWashingProcessPage extends LinenScreen {

    public static final String ROUTE = "/ancillary/linen-washing-process";

    public LinenWashingProcessPage(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }

    @Override
    protected boolean listShown() { return button(main(), "Search").isVisible() && dateBox("From Date").isVisible(); }

    /** Outcome of one Search. */
    public static final class Search {
        public int status, rows;
        public String messages = "";
        public boolean sent() { return status > 0; }
        @Override public String toString() {
            return (sent() ? "HTTP " + status : "no request sent") + ", " + rows + " row(s)" + (messages.isEmpty() ? ", no message" : ", message: " + messages);
        }
    }

    public Search search(String from, String to) {
        date("From Date", from);
        date("To Date", to);
        clearMessages();
        Search s = new Search();
        try {
            Response r = page.waitForResponse(x -> x.url().contains("/linen-washing-process/list"),
                    new Page.WaitForResponseOptions().setTimeout(15000), () -> button(main(), "Search").click(click()));
            s.status = r.status();
        } catch (Exception e) { s.status = 0; }
        page.waitForTimeout(1500);
        s.rows = rowCount(0);
        s.messages = feedback(1000);
        return s;
    }

    /** Leaves the screen through another Linen menu entry and comes back, so the list starts again. */
    public String reopen() {
        String away = new LinenMachine(page).open();
        return away.isEmpty() ? open() : away;
    }

    public boolean onForm() { return page.url().contains(ROUTE + "/new"); }

    /** @return "" when a fresh entry form is open */
    public String openForm() {
        if (onForm()) { String why = back(); if (!why.isEmpty()) return why; }
        String why = open();
        if (!why.isEmpty()) return why;
        if (!press("New")) return "the New button could not be clicked";
        try { button(main(), "Save").last().waitFor(new Locator.WaitForOptions().setTimeout(30000)); }
        catch (Exception e) { return "the entry form did not appear"; }
        page.waitForTimeout(2000);
        return "";
    }

    public String back() {
        if (!press("Back")) return "the Back button could not be clicked";
        return waitForList(20000) ? "" : "after Back the screen is " + route();
    }

    /** Types into an autocomplete box and counts what it offers. @return {status of the lookup call (0 = none), suggestions} */
    public int[] lookup(String label, String text, int timeoutMs) {
        int status = 0;
        try {
            Response r = page.waitForResponse(x -> x.url().contains("/linen-washing-process/items"),
                    new Page.WaitForResponseOptions().setTimeout(timeoutMs), () -> type(label, text));
            status = r.status();
        } catch (Exception e) { status = 0; }
        page.waitForTimeout(2000);
        return new int[]{status, suggestions().count()};
    }

    public void pickFirstSuggestion() {
        suggestions().first().click(click());
        page.waitForTimeout(800);
    }

    /** Fills the entry boxes and presses Enter in Quantity. */
    public String addItem(String code, String name, String qty) {
        type("Item Code", code);
        page.keyboard().press("Escape");
        type("Item Name", name);
        page.keyboard().press("Escape");
        type("Quantity", qty);
        return enterInQuantity();
    }

    public String enterInQuantity() {
        clearMessages();
        box("Quantity").press("Enter");
        page.waitForTimeout(1000);
        return feedback(1500);
    }

    /** Current Schedule rows as "code | name | quantity". */
    public List<String> schedule() {
        List<String> out = new ArrayList<>();
        for (Map<String, String> r : tableRows(0)) out.add(r.getOrDefault("itemcode", "") + " | " + r.getOrDefault("itemname", "") + " | " + r.getOrDefault("quantity", ""));
        return out;
    }

    public void delete(int row) {
        button(main().locator("table tbody tr").nth(row), "Delete").click(click());
        page.waitForTimeout(800);
    }
}
