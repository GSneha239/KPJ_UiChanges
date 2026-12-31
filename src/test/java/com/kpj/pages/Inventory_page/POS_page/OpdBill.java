package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Billing &gt; OPD Bill: turns the charges of a visit (a Credit In Bill pharmacy sale is one) into a final bill on credit, which the settlement screens then list. */
public class OpdBill extends BasePage {

    public static final String ROUTE = "/billing/opd-bill";

    private final PurchaseUi ui;

    /** The questions answered while saving, and the server's status. */
    public String asked = "";
    public int status = 0;
    /** The server's answers behind a refused save. */
    public String reply = "";

    public OpdBill(Page page, PurchaseUi ui) { super(page); this.ui = ui; }

    public boolean open() { return ui.openNested(ROUTE, "Billing") && ui.ready("Save"); }

    /** Finds the patient and waits for the charges; returns the message shown ("" = found). */
    public String find(String mrn) {
        String said = ui.findPatient("#ob-mrn", mrn);
        for (int i = 0; i < 30 && !(net() > 0); i++) ui.pause(500);
        return said;
    }

    private double figure(String caption) {
        Matcher m = Pattern.compile(caption + "\\s+(-?[\\d,]+\\.\\d{2})").matcher(PurchaseUi.clean(page.locator("main").innerText()));
        String last = "";
        while (m.find()) last = m.group(1);
        return last.isEmpty() ? Double.NaN : Double.parseDouble(last.replace(",", ""));
    }

    public double net() { return figure("Net amount"); }

    public double self() { return figure("Self"); }

    public double company() { return figure("Corporate / insurance"); }

    /** Ticks or unticks an option at the foot: "Generate bill", "Final", "Credit". */
    public boolean set(String caption, boolean on) {
        Locator box = page.locator("main label:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + caption + "\\s*$"))).locator("input").first();
        if (box.count() == 0) return false;
        if (box.isEnabled() && box.isChecked() != on) { box.click(); ui.pause(800); }
        return box.isChecked() == on;
    }

    /** "Final" looks chosen from the start, but the bill is then saved as an interim one: only a click on it counts, so Interim is clicked first. */
    public boolean chooseFinal() { return set("Interim", true) && set("Final", true); }

    /** The list shows 25 charges a page and the newest is the last one: chooses the largest Page Size. Returns the number of charges, 0 when it is not shown. */
    private int showAll() {
        Locator panel = page.locator("main .ag-paging-panel:visible").first();
        if (panel.count() == 0) return 0;
        Matcher total = Pattern.compile("\\bof\\s+([\\d,]+)").matcher(PurchaseUi.clean(panel.innerText()));
        int count = total.find() ? Integer.parseInt(total.group(1).replace(",", "")) : 0;
        Locator size = panel.locator(".ag-paging-page-size .ag-picker-field-wrapper").first();
        if (count > 25 && size.count() > 0) {
            Locator largest = page.locator(".ag-list-item:visible");
            Locator onePage = panel.filter(new Locator.FilterOptions().setHasText(Pattern.compile("to\\s*" + count + "\\s*of")));
            for (int i = 0; i < 6 && onePage.count() == 0; i++) try {       // the list sometimes closes again at once
                if (largest.count() == 0) { size.scrollIntoViewIfNeeded(); size.click(new Locator.ClickOptions().setTimeout(5000)); }
                ui.pause(700);
                largest.last().click(new Locator.ClickOptions().setTimeout(4000));
                ui.pause(1500);
            } catch (RuntimeException e) { System.out.println("OpdBill: Page Size, trying again - " + PurchaseUi.firstLine(e)); }
        }
        return count;
    }

    private int lastRow() {
        int last = -1;
        for (Locator r : page.locator("main .ag-row[row-index]:has(select[aria-label='Cost center'])").all()) last = Math.max(last, Integer.parseInt(r.getAttribute("row-index")));
        return last;
    }

    private Locator in(int row, String control) { return page.locator("main .ag-row[row-index='" + row + "'] " + control).first(); }

    /** The grid draws its rows again while the charges load: a row that has just been replaced is looked up again. */
    private void scrollTo(int row, String control) {
        for (int i = 0; ; i++) try { in(row, control).scrollIntoViewIfNeeded(new Locator.ScrollIntoViewIfNeededOptions().setTimeout(5000)); return; }
        catch (RuntimeException e) { if (i == 5) throw e; ui.pause(700); }
    }

    /** The charges that are still to be billed and are no pharmacy sale. */
    public int unbilledFees() {
        for (int i = 0; i < 20 && lastRow() < 0; i++) ui.pause(500);
        return page.locator("main .ag-row[row-index] button[aria-label='Medicine charges'][disabled]").count();
    }

    /**
     * Chooses the cost center of every charge to be billed: a bill is not saved without it. With {@code newestOnly} the last charge (the sale just
     * saved) stays in the bill and "Include in bill" is unticked on the older ones, which are left unbilled. Returns the number of charges in the bill.
     */
    public int charges(boolean newestOnly, String costCenter) { return charges(newestOnly, false, costCenter); }

    /** Keeps every charge except the pharmacy sales (their "Medicine charges" button is enabled) in the bill: for a new patient that is the registration fee. */
    public int withoutSales(String costCenter) { return charges(false, true, costCenter); }

    private int charges(boolean newestOnly, boolean noSales, String costCenter) {
        int listed = showAll();
        int last = -1;
        for (int seen = lastRow(); seen > last; seen = lastRow()) {       // a long list draws its rows while it is scrolled
            last = seen;
            scrollTo(last, "select[aria-label='Cost center']");
            ui.pause(600);
        }
        if (listed > 0 && last + 1 != listed) { System.out.println("OpdBill: " + (last + 1) + " of " + listed + " charges are shown"); return -1; }
        int billed = 0;
        for (int i = last; i >= 0; i--) {
            Locator include = in(i, "input[aria-label='Include in bill']");
            if (include.count() == 0) return -1;
            scrollTo(i, "input[aria-label='Include in bill']");
            boolean sale = noSales && in(i, "button[aria-label='Medicine charges']:not([disabled])").count() > 0;
            if (newestOnly && i < last || sale) {
                for (int k = 0; k < 4 && in(i, "input[aria-label='Include in bill']").isChecked(); k++) {
                    ui.pause(300);
                    in(i, "input[aria-label='Include in bill']").click();
                    for (int w = 0; w < 6 && in(i, "input[aria-label='Include in bill']").isChecked(); w++) ui.pause(250);
                }
                if (in(i, "input[aria-label='Include in bill']").isChecked()) return -1;
                continue;
            }
            Locator cost = in(i, "select[aria-label='Cost center']");
            cost.selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(costCenter));
            ui.pause(400);
            Object now = in(i, "select[aria-label='Cost center']").evaluate("s => s.options[s.selectedIndex]?.text.trim() || ''");
            if (!costCenter.equals(String.valueOf(now))) return -1;
            billed++;
        }
        ui.pause(800);
        return billed;
    }

    /** Clicks Save and answers the screen's questions (final bill, cost centers, save as general public); returns the messages shown. */
    public String save() {
        asked = "";
        status = 0;
        reply = "";
        java.util.List<Response> answers = new java.util.ArrayList<>();
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(500);
        java.util.function.Consumer<Response> listen = r -> { if ("POST".equals(r.request().method()) && r.url().contains("/api/") && r.url().toLowerCase().contains("bill")) { status = r.status(); answers.add(r); } };
        page.onResponse(listen);
        String said = "";
        try {
            ui.button("Save").click();
            for (long end = System.currentTimeMillis() + 90000; System.currentTimeMillis() < end; ) {
                ui.pause(400);
                Locator dialog = page.locator("[role=alertdialog]:visible, [role=dialog]:visible");
                if (dialog.count() > 0) {
                    Locator go = dialog.last().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*(Yes|Validated|Continue|OK)\\s*$", Pattern.CASE_INSENSITIVE)));
                    if (go.count() > 0) {
                        String text = PurchaseUi.clean(dialog.last().innerText());
                        asked += (asked.isEmpty() ? "" : " | ") + text;
                        go.first().click();
                        ui.pause(900);
                        if (text.contains("Cost Center is missing") || text.contains("has not been opened")) return text;
                        continue;
                    }
                }
                said = ui.toastNow();
                if (!said.isEmpty()) break;
            }
        } finally { page.offResponse(listen); }
        // the screen only says "Error": the server's own answer to the last calls tells why
        for (Response r : answers.subList(Math.max(0, answers.size() - 2), answers.size())) try {
            String text = PurchaseUi.clean(r.text());
            reply += (reply.isEmpty() ? "" : " | ") + r.url().replaceAll("^.*/api/", "") + " " + r.status() + " " + text.substring(0, Math.min(300, text.length()));
            String sent = String.valueOf(r.request().postData());
            if (r.url().endsWith("/bill")) System.out.println("OpdBill: sent " + sent.substring(0, Math.min(600, sent.length())) + " -> " + text.substring(0, Math.min(600, text.length())));
        } catch (RuntimeException ignore) { }
        ui.pause(3000);
        ui.closeOtherTabs();
        return said;
    }
}
