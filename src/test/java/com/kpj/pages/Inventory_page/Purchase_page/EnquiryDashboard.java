package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Inventory &gt; Purchase &gt; Enquiry Dashboard in the new nHIS UI: Complete / Pending tiles of Enquiry, Quotation and Purchase
 * (tiles 0-5, two for each section) and one list for each section.
 */
public class EnquiryDashboard extends BasePage {

    public static final String ROUTE = "/inventory/enquiry-dashboard";
    public static final String[] SECTIONS = {"Enquiry", "Quotation", "Purchase"};

    public final PurchaseUi ui;

    public EnquiryDashboard(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public boolean navigateViaMenu() { return ui.open(ROUTE) && ui.ready("Search"); }

    public String chooseStore(String name) { return ui.choose("ed-store", 0, name); }

    public String pickDates(String from, String to) { return ui.pickDate("ed-from", from) + " to " + ui.pickDate("ed-to", to); }

    public String search() {
        ui.searchList("/api/inventory/enquiry-dashboard/counts");
        ui.pause(1500);
        return ui.toastNow();
    }

    /** Search with dates the app must refuse: no request is sent, only a message. */
    public String searchRefused() { return ui.act(ui.button("Search"), 5000); }

    private Locator tiles() {
        return page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*(Complete|Pending)\\s*\\d+\\s*$")));
    }

    /** The six tile numbers, or an empty list when the tiles are not shown. */
    public List<Integer> counts() {
        List<Integer> out = new ArrayList<>();
        for (String t : tiles().allInnerTexts()) out.add(Integer.parseInt(t.replaceAll("\\D", "")));
        return out;
    }

    public void openTile(int index) { tiles().nth(index).click(); ui.pause(1200); }

    private Locator table(int section) { return page.locator("main table").nth(section); }

    /** First column of the section's list. */
    public List<String> numbers(int section) {
        List<String> out = new ArrayList<>();
        Locator rows = table(section).locator("tbody tr").filter(new Locator.FilterOptions().setHasNotText("No records"));
        for (int i = 0; i < rows.count(); i++) out.add(PurchaseUi.clean(rows.nth(i).locator("td").first().innerText()));
        return out;
    }

    public String firstRow(int section) { return PurchaseUi.clean(table(section).locator("tbody tr").first().innerText()); }

    public void sortByFirstColumn(int section) { table(section).locator("th button").first().click(); ui.pause(900); }

    public void filterList(int section, String text) {
        page.locator("main input[placeholder^='Search']:visible, main input[aria-label^='Search']:visible").nth(section).fill(text);
        ui.pause(1000);
    }

    /** Copy / CSV / Excel / PDF / Print of the section's list. */
    public Locator listButton(int section, String name) {
        return page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + name + "\\s*$")))
                .or(page.locator("main button[aria-label='" + name + "']:visible")).nth(section);
    }
}
