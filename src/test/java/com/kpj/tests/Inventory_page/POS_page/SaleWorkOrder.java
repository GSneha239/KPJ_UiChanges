package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; POS &gt; Sale Work Order on the new UI (/pharmacy/sale-work-order). SAVES ONE REAL SALE ORDER, dispenses it and bills it in Pharmacy Sale. */
public class SaleWorkOrder extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public SaleWorkOrder() { super("Inventory_POS_SaleWorkOrder"); }

    public static void main(String[] args) { SaleWorkOrder t = new SaleWorkOrder(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - POS - Sale Work Order", "Inventory > POS > Sale Work Order (/pharmacy/sale-work-order)", "&#9888; Saves ONE REAL sale order for a test patient, finds it here, prints it, dispenses it and saves the sale.");
        s.start("Sale Work Order", "/pharmacy/sale-work-order");
        ui.choose("wo-store", 0, InventorySteps.MAIN);
        s.refused("Dispense before searching", "Dispense", "sale work order");
        s.dates("wo-from", "wo-to", 12);
        s.searchStep();
        s.selectAndVerify(s.rows(0).first());
        tickDrug();
        s.report("Click Print and verify the PDF", "Print");
        s.report("Click Print Drug Label and verify the PDF", "Print Drug Label");
        filters();

        // the test's own order: nothing of another patient is dispensed
        s.must("[Prepare] Open Pharmacy Sale Order", "Open /pharmacy/sale-order", "The screen is shown", s.open("/pharmacy/sale-order"), page.url());
        s.sellOneItem("so", System.getProperty("pharmacysaleorder.mrn", "1100339490"), "Panadol", "2");
        String mrn = page.locator("#so-mrn").inputValue().trim();
        if (!s.save("[Prepare] Save a sale order", "Save", false)) return;

        String number = findOrder(mrn);
        s.refused("[Dispense] Without ticking a drug", "Dispense", "drug");
        tickDrug();
        for (int i = 0; i < 20 && s.rows(2).count() == 0; i++) ui.pause(500);
        s.must("[Dispense] The drug's batches are listed", "Tick the drug", "Batch Details shows its batches", s.rows(2).count() > 0, s.rows(2).count() + " batch(es) " + ui.toastNow());
        s.refused("[Dispense] Without ticking a batch", "Dispense", "batch");
        int before = s.rows(2).count();
        if (before > 1) {
            s.rows(2).last().locator("button").first().click();
            ui.pause(900);
            s.check("[Dispense] Remove a batch from the list", "Click Delete on the last batch", "The line is gone", s.rows(2).count() == before - 1, before + " -> " + s.rows(2).count());
        }
        Locator batch = s.rows(2).first();
        batch.locator("input[type=checkbox]").first().click();
        ui.pause(700);
        s.check("[Dispense] Tick a batch", "Tick the first batch", "It is ticked", batch.locator("input[type=checkbox]").first().isChecked(), PurchaseUi.clean(batch.innerText()));
        dispense(number, mrn);
    }

    private void tickDrug() {
        Locator box = s.rows(1).first().locator("input[type=checkbox]").first();
        box.click();
        ui.pause(1000);
        s.check("Tick the drug in Drug Details", "Tick the first drug", "The drug is ticked", box.isChecked(), PurchaseUi.clean(s.rows(1).first().innerText()));
    }

    /** The three filter boxes above the list, each with a value of the first row. */
    private void filters() {
        Locator first = s.rows(0).first();
        String[][] all = { {"Sale Work Order No", "1"}, {"MRN", "3"}, {"Patient Name", "4"} };
        for (String[] f : all) {
            String value = PurchaseUi.clean(first.locator("td").nth(Integer.parseInt(f[1])).innerText());
            if (value.isEmpty()) { s.skipped("Filter by " + f[0], "Type a value", "Only matching rows", f[0] + " is empty on the first record"); continue; }
            Locator box = page.locator("main input[aria-label='Filter " + f[0] + "']");
            box.fill(value);
            ui.pause(900);
            int shown = s.rows(0).count(), hits = s.rows(0).filter(new Locator.FilterOptions().setHasText(value)).count();
            s.check("Filter by " + f[0], "Type " + value, "Only matching rows stay", shown > 0 && shown == hits, hits + " of " + shown + " row(s) match");
            box.fill("");
            ui.pause(600);
        }
    }

    /** Finds the order just saved for the patient (the newest pending one), ticks it and returns its number. */
    private String findOrder(String mrn) {
        s.must("[Own order] Open Sale Work Order", "Open /pharmacy/sale-work-order", "The screen is shown", s.open("/pharmacy/sale-work-order"), page.url());
        ui.choose("wo-store", 0, InventorySteps.MAIN);
        s.dates("wo-from", "wo-to", 0);
        s.clickSearch();
        page.locator("main input[aria-label='Filter MRN']").fill(mrn);
        ui.pause(1000);
        Locator pending = s.rows(0).filter(new Locator.FilterOptions().setHasText("Pending"));
        s.must("[Own order] The saved order is listed", "Today, Search, filter MRN " + mrn, "It is listed as Pending", pending.count() > 0,
                pending.count() > 0 ? PurchaseUi.clean(pending.first().innerText()) : "No pending order of this patient among " + s.rows(0).count() + " record(s); " + s.lastSearch);
        String number = "";
        Locator newest = pending.first();
        for (int i = 0; i < pending.count(); i++) {
            String no = PurchaseUi.clean(pending.nth(i).locator("td").nth(1).innerText());
            if (no.length() > number.length() || (no.length() == number.length() && no.compareTo(number) > 0)) { number = no; newest = pending.nth(i); }
        }
        s.selectAndVerify(newest);
        return number;
    }

    /** Dispense opens Pharmacy Sale with the drug filled in; saving that sale completes the order. */
    private void dispense(String number, String mrn) {
        ui.button("Dispense").click();
        String said = "";
        for (int i = 0; i < 60 && !page.url().endsWith("/pharmacy/sale"); i++) { ui.pause(500); s.answerYes(); if (said.isEmpty()) said = ui.toastNow(); }
        s.must("[Dispense] Click Dispense", "Click Dispense on order " + number, "Pharmacy Sale opens to bill it", page.url().endsWith("/pharmacy/sale"), page.url() + " " + said);
        Locator line = page.locator("main tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("button[aria-label*='Delete' i]")));
        for (int i = 0; i < 40 && line.count() == 0; i++) { ui.pause(500); s.answerYes(); }
        ui.pause(2500);
        com.kpj.pages.Inventory_page.POS_page.PharmacySale sale = new com.kpj.pages.Inventory_page.POS_page.PharmacySale(page);
        s.check("[Sale] The patient and the drug are filled in", "Look at Pharmacy Sale", "MRN " + mrn + " with the Panadol line, quantity 2", sale.shows(mrn) && line.count() > 0 && "2".equals(sale.lineValue("Quantity")),
                "Patient " + sale.patientName() + ", " + line.count() + " line(s), quantity " + sale.lineValue("Quantity") + ", net " + sale.netAmount() + " " + ui.toastNow());
        if (line.count() == 0) return;
        String toast = sale.saveSale();
        if (!s.check("[Sale] Save the sale", "Click Save", "A success message is shown", PurchaseUi.isSuccess(toast), toast + " " + sale.saleNo + " [" + sale.ui.lastHttp + "]")) return;

        s.open("/pharmacy/sale-work-order");
        ui.choose("wo-store", 0, InventorySteps.MAIN);
        s.dates("wo-from", "wo-to", 0);
        s.clickSearch();
        Locator row = s.rows(0).filter(new Locator.FilterOptions().setHasText(number));
        String text = row.count() > 0 ? PurchaseUi.clean(row.first().innerText()) : "";
        s.check("[Own order] It is completed", "Today, Search, look at " + number, "Status Completed", text.contains("Completed"), text.isEmpty() ? number + " is not listed" : text);
    }
}
