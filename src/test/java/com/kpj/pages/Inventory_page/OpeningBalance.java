package com.kpj.pages.Inventory_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Inventory &gt; Opening Balance in the new nHIS UI: list &gt; New &gt; Get items (item search dialog: Store, Search, tick, OK)
 * &gt; fill the item line (barcode, batch, expiry, loose qty, pack cost, pack MRP) &gt; Save, then find it in the list.
 *
 * <p>The expiry box is a plain month/year (MM/yy) text field with no calendar, so it is the one value that is typed.</p>
 */
public class OpeningBalance extends BasePage {

    private static final String ROUTE = "/inventory/opening-balance";

    private final NewUi ui;

    public OpeningBalance(Page page) { super(page); this.ui = new NewUi(page); }

    public String lastBodyText = "", lastMenu = "", lastRoute = "", lastNew = "", lastGetItems = "",
            lastSearch = "", lastTick = "", lastOk = "", lastDetails = "", lastSave = "", lastSaveDiagnostics = "";
    public String lastPickerStore = "";
    /** What the server answered to the last Save (status, path, start of the body); empty when Save made no write request. */
    public String lastSaveHttp = "";

    // ---- navigation ----------------------------------------------------------

    public boolean navigateViaMenu(String baseUrl) {
        ui.openMenu("Inventory", ROUTE);
        lastRoute = ROUTE;
        if (!onScreen()) ui.go(ROUTE);
        lastMenu = describeMenu();
        return onScreen();
    }

    public String describeMenu() {
        return String.valueOf(page.evaluate("() => [...document.querySelectorAll('a[href^=\"/inventory/\"]')]"
                + ".map(a=>a.textContent.replace(/\\s+/g,' ').trim()).filter(Boolean).join(', ')"));
    }

    public boolean onScreen() { return page.url().contains(ROUTE) && page.locator("#ob-from").count() > 0; }

    // ---- descriptions --------------------------------------------------------

    public String describeControls() { return describe("main"); }

    public String describeDialogControls() { return describe("[role=dialog]"); }

    private String describe(String root) {
        return String.valueOf(page.evaluate("r => { const all=[...document.querySelectorAll(r)].filter(e=>e.getClientRects().length);"
                + " const box=all[all.length-1]; if(!box) return '(not open)';"
                + " return [...box.querySelectorAll('label,button,input[aria-label]')].filter(e=>e.getClientRects().length)"
                + "  .map(e=>(e.getAttribute('aria-label')||e.textContent||'').replace(/\\s+/g,' ').trim()).filter(t=>t&&!t.startsWith('Filter')).slice(0,40).join(' | '); }", root));
    }

    // ---- New ------------------------------------------------------------------

    public String clickNew() {
        try {
            page.locator("main a[href='" + ROUTE + "/new']").first().click(new Locator.ClickOptions().setTimeout(8000));
            button("Get items").waitFor(new Locator.WaitForOptions().setTimeout(20000));
        } catch (Exception e) {
            lastNew = "New did not open the entry form: " + e.getMessage().split("\n")[0];
            return lastNew;
        }
        lastNew = "clicked New — the entry form is open (Get items is shown)";
        return lastNew;
    }

    public boolean formOpen() { return page.url().contains(ROUTE + "/new") && button("Get items").count() > 0; }

    public boolean newClicked() { return lastNew != null && lastNew.contains("form is open"); }

    private Locator button(String text) {
        return page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(text)).first();
    }

    // ---- item picker -----------------------------------------------------------

    private Locator dialog() {
        return page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHas(page.locator("#pis-code"))).last();
    }

    private Locator pickerRows() {
        return dialog().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[type=checkbox]")));
    }

    public String clickGetItems() {
        try {
            button("Get items").click(new Locator.ClickOptions().setTimeout(8000));
            dialog().waitFor(new Locator.WaitForOptions().setTimeout(15000));
        } catch (Exception e) {
            lastGetItems = "the item search dialog did not open: " + e.getMessage().split("\n")[0];
            return lastGetItems;
        }
        waitForAngular(1500);
        lastGetItems = "clicked Get items — the Item search dialog is open";
        return lastGetItems;
    }

    public boolean itemPickerOpen() { return dialog().count() > 0; }

    public String enterItemCodeAndName(String code, String name) {
        page.locator("#pis-code").fill(code);
        page.locator("#pis-name").fill(name);
        return "Item code \"" + code + "\", Item name \"" + name + "\"";
    }

    public boolean itemCodeAndNameEntered() { return page.locator("#pis-code").count() > 0; }

    /** Chooses the dialog's Store: {@code -Dstore=} if given, else Pharmacy Main Store, else the first pharmacy store. */
    public String selectPickerStore() {
        try {
            lastPickerStore = chooseStore("pis-store");
        } catch (Exception e) {
            lastPickerStore = "";
            return "no Store could be selected: " + e.getMessage().split("\n")[0];
        }
        return lastPickerStore;
    }

    private String chooseStore(String id) {
        page.locator("p-select:has(#" + id + "), #" + id).first().click();
        Locator options = page.locator("[role=option]:visible");
        options.first().waitFor(new Locator.WaitForOptions().setTimeout(15000));
        Locator pick = null;
        for (String wanted : new String[]{System.getProperty("store", "Pharmacy Main Store"), "Pharmacy"}) {
            Locator m = options.filter(new Locator.FilterOptions().setHasText(wanted));
            if (m.count() > 0) { pick = m.first(); break; }
        }
        if (pick == null) pick = options.first();
        String text = pick.innerText().trim();
        pick.click();
        waitForAngular(800);
        return text;
    }

    public boolean pickerStoreSelected() { return !lastPickerStore.isEmpty(); }

    public String clickSearch() {
        try {
            dialog().locator("button:text-is('Search')").first().click();
            pickerRows().first().waitFor(new Locator.WaitForOptions().setTimeout(45000));
        } catch (Exception e) {
            lastSearch = "no items listed: " + e.getMessage().split("\n")[0] + " " + ui.popups();
            return lastSearch;
        }
        waitForAngular(800);
        lastSearch = pickerRows().count() + " item(s) on the first page";
        return lastSearch;
    }

    public int rowCount() { return itemPickerOpen() ? pickerRows().count() : 0; }

    public String describeRows() {
        List<String> out = new ArrayList<>();
        Locator rows = pickerRows();
        for (int i = 0; i < Math.min(5, rows.count()); i++) out.add(rowName(rows.nth(i)));
        return rows.count() + " on the page, e.g. " + String.join("; ", out);
    }

    private String rowName(Locator row) {
        Locator cells = row.locator("td");
        return cells.nth(1).innerText().trim() + " " + cells.nth(2).innerText().trim();
    }

    public String tickFirstItem() {
        try {
            Locator row = pickerRows().first();
            String name = rowName(row);
            row.locator("input[type=checkbox]").first().check();
            waitForAngular(600);
            lastTick = name;
        } catch (Exception e) {
            lastTick = "(the item could not be ticked: " + e.getMessage().split("\n")[0] + ")";
        }
        return lastTick;
    }

    public boolean itemTicked() {
        return itemPickerOpen() && pickerRows().first().locator("input[type=checkbox]").first().isChecked();
    }

    public String clickOk() {
        try {
            dialog().locator("button:text-is('OK')").first().click();
            line("Batch code").waitFor(new Locator.WaitForOptions().setTimeout(20000));
        } catch (Exception e) {
            lastOk = "OK did not add the item: " + e.getMessage().split("\n")[0] + " " + ui.popups();
            return lastOk;
        }
        waitForAngular(800);
        lastOk = "clicked \"OK\" — the item line is on the form";
        return lastOk;
    }

    public boolean okClicked() { return lastOk != null && lastOk.startsWith("clicked \""); }

    // ---- item line -------------------------------------------------------------

    private Locator line(String field) { return page.locator("main input[aria-label^='" + field + " ']").first(); }

    public String enterItemDetails(String barcode, String batchCode, String expiryDate, String looseQty,
                                   String packCost, String packMrp) {
        String[][] fields = {{"Barcode", barcode}, {"Batch code", batchCode}, {"Expiry date", expiryDate},
                {"Loose qty", looseQty}, {"Pack cost", packCost}, {"Pack MRP", packMrp}};
        List<String> got = new ArrayList<>();
        for (String[] f : fields) {
            Locator box = line(f[0]);
            if (box.count() == 0) { got.add(f[0] + "=(no-field)"); continue; }
            box.fill(f[1]);
            box.press("Tab");
            waitForAngular(300);
            String held = box.inputValue();
            boolean cut = (f[0].equals("Barcode") || f[0].equals("Batch code")) && !held.equalsIgnoreCase(f[1]);
            got.add(f[0] + "=[" + held + "]" + (cut ? " (cut from " + f[1] + ")" : ""));
        }
        lastDetails = String.join(", ", got);
        return lastDetails;
    }

    public boolean detailsEntered() {
        return lastDetails != null && !lastDetails.contains("(no-") && !lastDetails.contains("(cut ") && !lastDetails.contains("=[]");
    }

    // ---- save ---------------------------------------------------------------

    /** A success message, judged strictly — configuration/transaction screens phrase refusals oddly too. */
    public static boolean isSuccess(String toast) {
        if (toast == null || toast.isBlank()) return false;
        String t = toast.toLowerCase();
        if (t.contains("already") || t.contains("please") || t.contains("error")
                || t.contains("not ")) return false;
        return t.contains("success") || t.contains("saved") || t.contains("added")
                || t.contains("inserted") || t.contains("updated");
    }

    /** Click <b>Save</b> (and confirm, if asked) and return the message the screen shows. */
    public String saveAndGetToast() {
        final List<String> saveHttp = new java.util.concurrent.CopyOnWriteArrayList<>();
        final Consumer<com.microsoft.playwright.Response> onSaveResp = r -> {
            try {
                String m = r.request().method();
                if (r.url().contains("/api/") && ("POST".equals(m) || "PUT".equals(m))) {
                    String body = r.text().replaceAll("\\s+", " ");
                    saveHttp.add(r.status() + " " + m + " " + r.url().replaceFirst("^https?://[^/]+", "")
                            + " -> " + body.substring(0, Math.min(260, body.length())));
                }
            } catch (Exception ignore) { }
        };
        page.onResponse(onSaveResp);
        String toast = "";
        boolean confirmed = false;
        try {
            button("Save").click(new Locator.ClickOptions().setTimeout(8000));
            long deadline = System.currentTimeMillis() + 20000;
            while (System.currentTimeMillis() < deadline) {
                page.waitForTimeout(400);
                Locator yes = page.locator("[role=alertdialog]:visible button, [role=dialog]:visible button")
                        .filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*(Yes|OK)\\s*$")));
                if (!confirmed && yes.count() > 0) { yes.first().click(); confirmed = true; continue; }
                String t = ui.popups();
                if (t.toLowerCase().matches(".*(success|saved|fail|error|please|mandatory|already|cannot|invalid).*")) { toast = t; break; }
            }
        } catch (Exception e) {
            toast = "";
            lastSaveDiagnostics = "Save could not be clicked: " + e.getMessage().split("\n")[0];
        } finally {
            page.offResponse(onSaveResp);
        }
        lastSaveHttp = String.join(" | ", saveHttp);
        lastSaveDiagnostics = "clicked Save" + (confirmed ? " and confirmed" : "") + (toast.isEmpty() ? "; no message within 20s" : "")
                + (lastSaveHttp.isEmpty() ? "" : "; server: " + lastSaveHttp);
        lastSave = toast;
        System.out.println("OpeningBalance: save -> " + lastSaveDiagnostics + " toast=\"" + toast + "\"");
        return toast;
    }

    // ---- check the saved record ------------------------------------------------

    /** Opens the list, searches today's opening balances and filters on the batch code; true when it is listed. */
    public boolean findInList(String batchCode) {
        ui.openMenu("Inventory", ROUTE);
        if (!onScreen()) ui.go(ROUTE);
        for (int attempt = 0; attempt < 2; attempt++) {
            if (attempt == 1) {
                try { chooseStore("ob-store"); } catch (Exception e) { return false; }
            }
            button("Search").click();
            waitForAngular(5000);
            Locator filter = page.locator("main input[aria-label='Filter Batch Code']");
            if (filter.count() > 0) { filter.first().fill(batchCode); waitForAngular(1200); }
            if (page.locator("main tbody tr, main [role=row]").filter(new Locator.FilterOptions().setHasText(batchCode)).count() > 0) return true;
        }
        return false;
    }
}
