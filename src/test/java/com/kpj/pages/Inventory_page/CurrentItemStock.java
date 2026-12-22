package com.kpj.pages.Inventory_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Inventory &gt; Current Item Stock in the new nHIS UI: search, select a stock line by clicking it, Print item label and
 * check the label that opens in a new tab.
 */
public class CurrentItemStock extends BasePage {

    private static final String ROUTE = "/inventory/current-stock";

    private final NewUi ui;

    public CurrentItemStock(Page page) { super(page); this.ui = new NewUi(page); }

    public String lastRoute = "", lastItemCode = "", lastItemName = "", lastBatch = "", lastStore = "", lastExpiry = "",
            lastRow = "", lastLabel = "", lastLabelUrl = "", lastToast = "";
    public boolean labelOk = false;
    public byte[] labelPng;

    // ---- navigation ------------------------------------------------------------------------------------------

    public boolean navigateViaMenu() {
        ui.openMenu("Inventory", ROUTE);
        lastRoute = ROUTE;
        if (!onScreen()) ui.go(ROUTE);
        return onScreen() && waitGrid();
    }

    public boolean onScreen() { return page.url().contains(ROUTE); }

    /** The stock lines of the table (the "No records" row has a single cell). */
    private Locator stockLines() {
        return page.locator("main table tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("td:nth-child(6)")));
    }

    /** Lists the stock: the new screen shows nothing until Search is clicked. */
    public boolean waitGrid() {
        try {
            page.locator("main button:text-is('Search')").first().click();
            stockLines().first().waitFor(new Locator.WaitForOptions().setTimeout(60000));
        } catch (Exception e) {
            System.out.println("CurrentItemStock: no stock lines - " + e.getMessage().split("\n")[0]);
            return false;
        }
        waitForAngular(600);
        return true;
    }

    public int stockRows() { return stockLines().count(); }

    // ---- select a row -------------------------------------------------------------------------------------------------

    public String selectRowByClick() {
        List<String> heads = new ArrayList<>();
        for (String t : page.locator("main table thead tr").first().locator("th").allInnerTexts()) heads.add(t.replaceAll("\\s+", " ").trim().toLowerCase());
        int iCode = heads.indexOf("item code"), iName = heads.indexOf("item name"), iBatch = heads.indexOf("batch code"),
                iStore = heads.indexOf("store name"), iExp = heads.indexOf("expiry date");
        if (iCode < 0 || iName < 0 || iBatch < 0) { System.out.println("CurrentItemStock: columns not found: " + heads); return ""; }
        Locator rows = stockLines();
        for (int i = 0; i < rows.count(); i++) {
            Locator row = rows.nth(i);
            List<String> c = new ArrayList<>();
            for (String t : row.locator("td").allInnerTexts()) c.add(t.replaceAll("\\s+", " ").trim());
            if (c.get(iCode).isEmpty() || c.get(iBatch).isEmpty()) continue;
            lastItemCode = c.get(iCode); lastItemName = c.get(iName); lastBatch = c.get(iBatch);
            lastStore = iStore >= 0 ? c.get(iStore) : "";
            lastExpiry = iExp >= 0 ? c.get(iExp) : "";
            lastRow = String.join(" | ", c.subList(0, Math.min(8, c.size())));
            try { row.locator("td").nth(iName).click(new Locator.ClickOptions().setTimeout(6000)); }
            catch (Exception e) { System.out.println("CurrentItemStock: row click failed - " + e.getMessage()); return ""; }
            waitForAngular(700);
            boolean selected = "true".equals(row.getAttribute("aria-selected"))
                    || String.valueOf(row.getAttribute("class")).matches(".*\\b(sel|selected)\\b.*");
            if (!selected) return "";
            return "clicked the row — item " + lastItemCode + " \"" + lastItemName + "\", store " + lastStore + ", batch " + lastBatch
                    + ", expiry " + lastExpiry + " — and it reads back as the selected row";
        }
        System.out.println("CurrentItemStock: no row with an item code and batch code");
        return "";
    }

    // ---- Print Item Label -----------------------------------------------------------------------------------------

    public String clickPrintItemLabelAndVerify() {
        labelOk = false; labelPng = null; lastLabel = ""; lastLabelUrl = ""; lastToast = "";
        int tabsBefore = page.context().pages().size();
        Locator print = page.locator("main button").filter(new Locator.FilterOptions().setHasText("Print item label"));
        if (print.count() == 0) { lastLabel = "the Print item label button was not found"; return lastLabel; }
        try { print.first().click(new Locator.ClickOptions().setTimeout(6000)); }
        catch (Exception e) { lastLabel = "Print item label could not be clicked: " + e.getMessage().split("\n")[0]; return lastLabel; }

        // the label opens in a new tab, which first shows about:blank and is then filled in
        Page tab = null;
        long deadline = System.currentTimeMillis() + 25000;
        while (System.currentTimeMillis() < deadline && tab == null) {
            java.util.List<Page> pages = page.context().pages();
            if (pages.size() > tabsBefore) {
                Page t = pages.get(pages.size() - 1);
                try { if (t.url() != null && t.url().toLowerCase().contains("frmcurrentstockbarcodereport")) tab = t; } catch (Exception ignore) { }
            }
            if (tab == null) page.waitForTimeout(400);
        }
        lastToast = ui.popups();
        if (tab == null) {
            lastLabel = "no Item Label tab opened" + (lastToast.isEmpty() ? "" : " — the screen said: " + lastToast);
            return lastLabel;
        }
        lastLabelUrl = tab.url();
        try { tab.waitForLoadState(com.microsoft.playwright.options.LoadState.LOAD, new Page.WaitForLoadStateOptions().setTimeout(10000)); } catch (Exception ignore) { }
        try { tab.waitForFunction("() => document.querySelector('img') && document.querySelector('img').naturalWidth>0", null, new Page.WaitForFunctionOptions().setTimeout(8000)); } catch (Exception ignore) { }

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> info = (Map<String, Object>) tab.evaluate("() => { const d=document;"
                    + " const txt=(d.body.innerText||'').replace(/\\s+/g,' ').trim();"
                    + " const imgs=[...d.querySelectorAll('img')].map(i=>({w:i.naturalWidth,h:i.naturalHeight,alt:i.alt||''}));"
                    + " return {title:d.title,text:txt,imgs:imgs}; }");
            String title = String.valueOf(info.get("title")), text = String.valueOf(info.get("text"));
            @SuppressWarnings("unchecked") java.util.List<Map<String, Object>> imgs = (java.util.List<Map<String, Object>>) info.get("imgs");
            boolean qr = imgs != null && imgs.stream().anyMatch(i -> ((Number) i.get("w")).intValue() > 0 && ((Number) i.get("h")).intValue() > 0);
            String qrDesc = imgs == null || imgs.isEmpty() ? "no image" : imgs.get(0).get("w") + "x" + imgs.get(0).get("h") + " px \"" + imgs.get(0).get("alt") + "\" image";
            boolean hasCode = text.contains(lastItemCode), hasBatch = text.contains(lastBatch), hasName = text.toLowerCase().contains(lastItemName.toLowerCase());
            boolean titled = title.equalsIgnoreCase("Item Label");
            labelOk = titled && qr && hasCode && hasBatch && hasName;
            lastLabel = "a new tab opened at " + lastLabelUrl + " — titled \"" + title + "\"" + (titled ? "" : " (expected \"Item Label\")")
                    + "; a " + qrDesc + (qr ? " (loaded)" : " (NOT loaded)")
                    + "; the label reads \"" + text + "\" — " + (hasCode ? "it shows" : "it does NOT show") + " the selected item code " + lastItemCode
                    + ", " + (hasBatch ? "the batch " : "NOT the batch ") + lastBatch + " and " + (hasName ? "the item name" : "NOT the item name") + ".";
        } catch (Exception e) {
            lastLabel = "a tab opened at " + lastLabelUrl + " but its content could not be read: " + e.getMessage().split("\n")[0];
        }
        // a picture of the label — the step's screenshot would otherwise show the stock list, not the label
        try {
            tab.bringToFront();
            labelPng = tab.screenshot(new Page.ScreenshotOptions().setTimeout(10000));
        } catch (Exception e) { System.out.println("CurrentItemStock: the label screenshot failed - " + e.getMessage().split("\n")[0]); }
        try { tab.close(); } catch (Exception ignore) { }
        try { page.bringToFront(); } catch (Exception ignore) { }
        System.out.println("CurrentItemStock: label -> " + lastLabel);
        return lastLabel;
    }
}
