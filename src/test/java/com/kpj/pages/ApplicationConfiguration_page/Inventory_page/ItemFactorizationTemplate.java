package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Inventory &gt; <b>Item Factorization Compounding Template</b> (menu label "Compounding/Repacking Template") in the redesigned nHIS UI. */
public class ItemFactorizationTemplate extends MasterScreen {

    public ItemFactorizationTemplate(Page page) { super(page, "Compounding/Repacking Template", "/inventory/compounding-repacking-template"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CT", "Syrup Template");
        type("tp-code", lastCode, "Template Code");
        type("tp-name", lastRemark, "Template Name");
        String store = select("tp-store", "Pharmacy Main Store", "Store");
        try { page.locator("main input[type=radio][value=C]").check(new Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Compounding could not be selected"); }
        String product = pickItem("Search", "syrup", "Finished Product");
        type("tp-mk", "10", "Makes");
        type("tp-sl", "30", "Shelf life");
        String ingredient = pickItem("Add ingredient", "tab", "Ingredient");
        try { page.locator("main tbody input[type=number]").first().fill("5", new Locator.FillOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("the ingredient quantity could not be entered"); }
        type("tp-proc", "Mix well and store below 25C", "Procedure");
        return "Template Code = " + lastCode + ", Template Name = " + lastRemark + ", Store = " + store + ", Transaction Type = Compounding, Finished Product = " + product
                + ", Makes = 10, Shelf life = 30 days, Ingredient = " + ingredient + " (quantity 5)";
    }

    /** Opens the item list with {@code opener}, searches it and selects the first item. */
    private String pickItem(String opener, String text, String what) {
        try {
            button(opener).click(new Locator.ClickOptions().setTimeout(8000));
            Locator list = page.locator("[role=dialog]:visible, .p-dialog:visible, .modal:visible").filter(new Locator.FilterOptions().setHasText("Select item")).first();
            list.locator("input").first().fill(text, new Locator.FillOptions().setTimeout(8000));
            list.locator("button").filter(new Locator.FilterOptions().setHasText("Search")).first().click();
            Locator row = list.locator("tbody tr").first();
            row.waitFor(new Locator.WaitForOptions().setTimeout(20000));
            String chosen = row.locator("td").nth(0).innerText().trim() + " " + row.locator("td").nth(1).innerText().trim();
            row.click();
            page.waitForTimeout(700);
            return chosen;
        } catch (Exception e) {
            System.out.println("ItemFactorizationTemplate.pickItem " + what + ": " + e.getMessage());
            problems.add(what + " could not be selected");
            return "";
        }
    }

    /** The form opens on the same address, with a New button. */
    @Override
    public boolean clickAdd() {
        problems.clear();
        try {
            button("New").click(new Locator.ClickOptions().setTimeout(8000));
            page.locator("#tp-code").waitFor(new Locator.WaitForOptions().setTimeout(15000));
            page.waitForTimeout(500);
        } catch (Exception e) { problems.add("the New form did not open"); }
        return ok();
    }

    /** This screen answers with a banner on the page, not a toast. */
    @Override
    protected Locator message() { return page.locator("main .notice:visible, .toast:visible").first(); }

    @Override
    public boolean saveSucceeded() { return lastToast.equalsIgnoreCase("Template saved"); }

    /** The table has no search box, so its rows are read directly. */
    @Override
    public java.util.List<String> searchInTable(String text) {
        page.waitForTimeout(1000);
        java.util.List<String> rows = tableRows();
        rows.removeIf(r -> !r.contains(text));
        return rows;
    }
}
