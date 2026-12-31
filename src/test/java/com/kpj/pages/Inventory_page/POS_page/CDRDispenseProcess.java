package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Inventory &gt; Point Of Sale &gt; CDR Dispense Process in the new nHIS UI: search of the prescriptions, their drugs, labels and lists. */
public class CDRDispenseProcess extends BasePage {

    public static final String ROUTE = "/pharmacy/cdr-dispense";
    private static final String API = "/api/pharmacy/medication-order/fetch";

    public final PurchaseUi ui;

    public CDRDispenseProcess(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public boolean open() { return ui.open("Inventory", "Point Of Sale", ROUTE) && ui.ready("Search"); }

    /** Search with a mandatory field empty: the message shown. */
    public String searchMessage() { return ui.act(ui.button("Search"), 6000); }

    /** Clicks Search and waits for the server; false when it gave no answer. */
    public boolean search() {
        ui.searchUrl = "";
        ui.searchStatus = 0;
        try {
            com.microsoft.playwright.Response r = page.waitForResponse(x -> x.url().contains(API), new Page.WaitForResponseOptions().setTimeout(60000), () -> ui.button("Search").click());
            ui.searchUrl = r.url();
            ui.searchStatus = r.status();
        } catch (Exception e) {
            System.out.println("CDRDispenseProcess: Search - " + PurchaseUi.firstLine(e));
        }
        ui.pause(2500);
        return ui.searchStatus == 200;
    }

    /** False when the screen does not answer for that long: a frozen page would otherwise block the test for good. */
    public boolean responds(int millis) {
        long end = System.currentTimeMillis() + millis;
        do {
            try { page.locator("main h1").first().innerText(new Locator.InnerTextOptions().setTimeout(15000)); return true; }
            catch (Exception e) { System.out.println("CDRDispenseProcess: no answer from the screen - " + PurchaseUi.firstLine(e)); }
        } while (System.currentTimeMillis() < end);
        return false;
    }

    public Locator rows() { return page.locator("main tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[aria-label^='Select prescription']"))); }

    /** "Showing 1–25 of 40 item(s)" under the prescriptions. */
    public String count() {
        Locator t = page.locator("main").getByText(java.util.regex.Pattern.compile("Showing .* item"));
        return t.count() == 0 ? "" : PurchaseUi.clean(t.first().innerText());
    }

    public String prescription(int row) { return String.valueOf(rows().nth(row).locator("input[aria-label^='Select prescription']").first().getAttribute("aria-label")).replace("Select prescription", "").trim(); }

    /** Ticks a prescription and waits for its drugs; true when the server sent them. */
    public boolean tick(int row) {
        try {
            page.waitForResponse(x -> x.url().contains(API), new Page.WaitForResponseOptions().setTimeout(40000),
                    () -> rows().nth(row).locator("input[aria-label^='Select prescription']").first().check());
        } catch (Exception e) { System.out.println("CDRDispenseProcess: tick - " + PurchaseUi.firstLine(e)); return false; }
        ui.pause(2500);
        return true;
    }

    public String press(String button) { return ui.act(ui.action(button), 5000); }

    /** Picks the language of the drug label, English when it is offered; returns it. */
    public String labelLanguage() {
        Locator list = page.locator("main .lang select:visible").first();
        if (list.count() == 0) return "";
        java.util.List<String> all = list.locator("option").allInnerTexts();
        if (all.size() < 2) return "";
        int pick = 1;
        for (int i = 1; i < all.size(); i++) if (all.get(i).toLowerCase().contains("english")) pick = i;
        list.selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(pick));
        ui.pause(600);
        return PurchaseUi.clean(all.get(pick));
    }

    public boolean enabled(String button) { return ui.action(button).count() > 0 && ui.action(button).isEnabled(); }

    public Locator advanced() { return page.locator("main button").filter(new Locator.FilterOptions().setHasText("Advanced Filter")).first(); }

    public boolean advancedShown() { return page.locator("main p-select:has(#mo-dstore)").count() > 0 && page.locator("main p-select:has(#mo-dstore)").first().isVisible(); }

    /** Dispense Process of the same menu: a prescription written in the EMR is dispensed there. */
    public static final String DISPENSE = "/pharmacy/medication-order";

    public boolean openDispense() { return ui.open("Inventory", "Point Of Sale", DISPENSE) && ui.ready("Search"); }

    private Locator box(String label) { return page.locator("main input[aria-label='" + label + "']:visible").first(); }

    /** Searches the MRN in a stage ("Screening", "Dispensing", "Dispense Process Completed"); true when the prescription is listed. */
    public boolean listed(String mrn, String stage, String prescription) {
        page.locator("#mo-mrn").fill(mrn);
        ui.choose("mo-progress", 0, stage);
        ui.pause(2500);
        search();
        if (box("Select prescription " + prescription).count() > 0) return true;
        // the server's clock runs ahead of this computer: near midnight it already dates the prescription tomorrow, and To Date (this computer's today) leaves it out
        ui.pickDate("mo-to", java.time.LocalDate.now().plusDays(1).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        search();
        return box("Select prescription " + prescription).count() > 0;
    }

    /** Ticks a prescription by its number and waits for its drugs. */
    public boolean tick(String prescription) {
        Locator b = box("Select prescription " + prescription);
        if (b.count() == 0) return false;
        if (!b.isChecked()) {
            try { page.waitForResponse(x -> x.url().contains(API), new Page.WaitForResponseOptions().setTimeout(40000), b::click); }
            catch (Exception e) { System.out.println("CDRDispenseProcess: tick " + prescription + " - " + PurchaseUi.firstLine(e)); return false; }
        }
        ui.pause(2500);
        return box("Screened").count() > 0;
    }

    /** True when the drug's own box "Screened", "Packed", "Checked" or "Dispensed" is ticked. */
    public boolean done(String stage) { return box(stage).count() > 0 && box(stage).isChecked(); }

    /** Ticks "Screened", "Packed", "Checked" or "Dispensed" on the drug; returns the message shown. */
    public String stage(String stage, String prescription) {
        for (int i = 0; i < 12 && !(box(stage).count() > 0 && box(stage).isEnabled()); i++) {
            if (i == 4) tick(prescription);
            ui.pause(700);
        }
        if (box(stage).count() == 0 || !box(stage).isEnabled()) return stage + " is locked";
        Locator drug = page.locator("main tr:has(input[aria-label='Screened']) input[aria-label^='Select ']:visible").first();     // the drug itself must be ticked first: "Please Select Item"
        if (drug.count() > 0 && drug.isEnabled() && !drug.isChecked()) { drug.click(); ui.pause(800); }
        String said = ui.act(box(stage), 15000);
        ui.pause(1500);
        return said;
    }

    /** Ticks every drug and clicks Save; returns the message shown. */
    public String saveAll() {
        Locator all = box("Select all drugs");
        if (all.count() > 0 && !all.isChecked()) { all.click(); ui.pause(1000); }
        return save();
    }

    public String save() { return ui.act(ui.button("Save"), 20000); }

}
