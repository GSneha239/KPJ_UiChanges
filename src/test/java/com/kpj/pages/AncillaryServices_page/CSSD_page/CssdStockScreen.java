package com.kpj.pages.AncillaryServices_page.CSSD_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * What the three CSSD receive / return screens of the redesigned application share: a filtered list with an item panel, a New form
 * with store drop-downs, plain tables, quantity boxes named after their item, Remarks and Save.
 */
public abstract class CssdStockScreen extends CssdScreen {

    protected CssdStockScreen(Page page) { super(page); }

    @Override
    protected boolean listShown() { return button(main(), "Search").isVisible() && dateBox("From date").isVisible(); }

    private Locator table(Locator scope, int index) { return scope.locator("table").nth(index); }

    /** Rows of the n-th table of the screen (0 = the upper list, 1 = the items). */
    public List<Map<String, String>> rows(int table) { return readRows(table(main(), table)); }

    public List<Map<String, String>> search() {
        button(main(), "Search").click(click());
        page.waitForTimeout(4000);
        return rows(0);
    }

    /** Clicks a row of the upper table. @return the rows of the item table */
    public List<Map<String, String>> selectRow(int index) {
        table(main(), 0).locator("tbody tr").nth(index).locator("td").nth(1).click(click());
        page.waitForTimeout(3000);
        return rows(1);
    }

    public void print() { button(main(), "Print").click(click()); }

    public boolean openNew() {
        try {
            main().getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("New").setExact(true)).first().click(click());
            button(main(), "Save").last().waitFor(new Locator.WaitForOptions().setTimeout(30000));
        } catch (Exception e) { return false; }
        page.waitForTimeout(2000);
        return true;
    }

    /** Types a date into a date box. @return what the box then holds */
    public String date(String label, String value) { return setDateBox(label, value); }

    /** @return what the quantity box of the item row then holds, or "" when the row has no box that can be typed into */
    public String enterQuantity(int row, String qty) {
        Locator box = table(main(), 1).locator("tbody tr").nth(row).locator("input[aria-label*=\"uantity of\"]").first();
        if (box.count() == 0 || !box.isEnabled()) return "";
        box.fill(qty);
        box.press("Tab");
        page.waitForTimeout(600);
        return box.inputValue();
    }

    public String enterRemarks(String text) {
        Locator box = main().getByRole(AriaRole.TEXTBOX, new Locator.GetByRoleOptions().setName(Pattern.compile("^Remarks\\s*\\*?$"))).first();
        box.fill(text);
        return box.inputValue();
    }

    /** WRITE: moves real stock. Only when the write steps are approved. @return the messages shown */
    public String save() {
        if (!writesApproved()) throw new IllegalStateException("write steps are not approved");
        clearMessages();
        button(main(), "Save").last().click(click());
        Locator ask = page.getByRole(AriaRole.ALERTDIALOG).filter(new Locator.FilterOptions().setHasText(Pattern.compile("\\?"))).last();
        try {
            ask.waitFor(new Locator.WaitForOptions().setTimeout(2000));
            button(ask, "Yes").click(click());
        } catch (Exception none) { }
        return String.join("; ", messages(15000));
    }

    // ---------------------------------------------------------------- search dialog (Return Item)

    private Locator dialog() { return page.getByRole(AriaRole.DIALOG).filter(new Locator.FilterOptions().setHasText("item search")).last(); }

    public boolean openDialog(String buttonName) {
        try {
            button(main(), buttonName).click(click());
            dialog().waitFor(new Locator.WaitForOptions().setTimeout(15000));
        } catch (Exception e) { return false; }
        page.waitForTimeout(800);
        return true;
    }

    public String dialogBox(String label) { return dialog().getByLabel(label, new Locator.GetByLabelOptions().setExact(true)).first().inputValue(); }

    public List<Map<String, String>> dialogSearch() {
        button(dialog(), "Search").click(click());
        page.waitForTimeout(4000);
        return readRows(table(dialog(), 0));
    }

    public List<Map<String, String>> dialogSelectRow(int index) {
        table(dialog(), 0).locator("tbody tr").nth(index).locator("td").nth(1).click(click());
        page.waitForTimeout(3000);
        return readRows(table(dialog(), 1));
    }

    public boolean dialogTick(int row) {
        Locator box = table(dialog(), 1).locator("tbody tr").nth(row).locator("input[type=checkbox]").first();
        box.check();
        return box.isChecked();
    }

    public boolean dialogOk() {
        button(dialog(), "OK").click(click());
        try { dialog().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN).setTimeout(10000)); } catch (Exception e) { return false; }
        page.waitForTimeout(800);
        return true;
    }
}
