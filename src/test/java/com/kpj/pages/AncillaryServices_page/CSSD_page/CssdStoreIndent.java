package com.kpj.pages.AncillaryServices_page.CSSD_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Store Indent List</b> in the redesigned application ({@code /inventory/store-indent/cssd}), its
 * <b>Manual indent</b> form ({@code /inventory/store-indent/new}) and <b>Auto indent</b> screen ({@code /inventory/auto-indent}).
 *
 * <p>Confirmed on L2 (23/12/2026) without saving: both buttons, the store drop-downs, Get items, the Item search dialog (its Store box is
 * read-only and holds the requesting store), the "stock exceeds reorder level" confirmation, the item rows of both screens. Save / Save indent
 * were never clicked, so the message, the indent number dialog and the report tab that may follow are <b>not confirmed</b>.</p>
 */
public class CssdStoreIndent extends CssdIndentList {

    public static final String ROUTE = "/inventory/store-indent/cssd";

    public CssdStoreIndent(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }

    // ---------------------------------------------------------------- opening the forms

    private boolean openBy(String buttonName, String path, String ready) {
        try {
            button(main(), buttonName).click(click());
            page.waitForURL(Pattern.compile(".*" + path + "([?#].*)?$"), new Page.WaitForURLOptions().setTimeout(30000));
            button(main(), ready).waitFor(new Locator.WaitForOptions().setTimeout(30000));
        } catch (Exception e) { return false; }
        page.waitForTimeout(1500);
        return true;
    }

    public boolean openManualIndent() { return openBy("Manual indent", "/inventory/store-indent/new", "Get items"); }

    public boolean openAutoIndent() { return openBy("Auto indent", "/inventory/auto-indent", "Save indent"); }

    // ---------------------------------------------------------------- manual indent: item search

    private Locator itemDialog() { return page.getByRole(AriaRole.DIALOG).filter(new Locator.FilterOptions().setHasText("Item search")).last(); }

    public boolean openItemSearch() {
        try {
            button(main(), "Get items").click(click());
            itemDialog().waitFor(new Locator.WaitForOptions().setTimeout(15000));
        } catch (Exception e) { return false; }
        page.waitForTimeout(800);
        return true;
    }

    /** The dialog's Store box (read-only on L2). */
    public String dialogStore() { return itemDialog().getByLabel("Store", new Locator.GetByLabelOptions().setExact(true)).first().inputValue(); }

    public List<Map<String, String>> searchItems() {
        Locator table = itemDialog().locator("table").first();
        button(itemDialog(), "Search").click(click());
        try { table.locator("tbody input[type=checkbox]").first().waitFor(new Locator.WaitForOptions().setTimeout(30000)); } catch (Exception e) { return List.of(); }
        page.waitForTimeout(1000);
        return readRows(table);
    }

    /** Answers "Yes" to the reorder level confirmation when it is shown. @return its text, or "" */
    private String confirmReorder() {
        Locator box = page.getByRole(AriaRole.ALERTDIALOG).filter(new Locator.FilterOptions().setHasText(Pattern.compile("reorder", Pattern.CASE_INSENSITIVE))).last();
        try { box.waitFor(new Locator.WaitForOptions().setTimeout(2000)); } catch (Exception none) { return ""; }
        String text = box.innerText().replaceAll("\\s+", " ").trim();
        button(box, "Yes").click(click());
        page.waitForTimeout(800);
        return text;
    }

    /** Ticks the item, presses OK and answers the reorder level question. Only fills the unsaved form. @return the question asked, or "" */
    public String takeItem(String itemName) {
        itemDialog().getByRole(AriaRole.CHECKBOX, new Locator.GetByRoleOptions().setName("Select " + itemName).setExact(true)).first().check();
        String asked = confirmReorder();
        button(itemDialog(), "OK").click(click());
        asked += confirmReorder();
        try { itemDialog().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN).setTimeout(5000)); }
        catch (Exception stillOpen) {
            button(itemDialog(), "OK").click(click());
            asked += confirmReorder();
            itemDialog().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN).setTimeout(10000));
        }
        page.waitForTimeout(800);
        return asked;
    }

    public void closeDialog() { if (itemDialog().isVisible()) button(itemDialog(), "Close").last().click(click()); }

    // ---------------------------------------------------------------- item rows (both forms)

    private Locator itemTable() { return main().locator("table").first(); }

    public List<Map<String, String>> formRows() { return readRows(itemTable()); }

    private Locator named(AriaRole role, String name) { return itemTable().getByRole(role, new Locator.GetByRoleOptions().setName(name).setExact(true)).first(); }

    public void deleteRow(int index) {
        itemTable().locator("tbody tr").nth(index).getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Delete")).click(click());
        page.waitForTimeout(800);
    }

    public boolean tickRow(String itemName) {
        Locator box = named(AriaRole.CHECKBOX, "Select " + itemName);
        box.check();
        return box.isChecked();
    }

    /** @param boxName "Indent quantity of " (manual indent) or "Unit quantity of " (auto indent), followed by the item name */
    public String enterQuantity(String boxName, String qty) {
        Locator box = named(AriaRole.TEXTBOX, boxName);
        if (box.count() == 0) box = itemTable().locator("input[aria-label=\"" + boxName.replace("\"", "\\\"") + "\"]").first();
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

    // ---------------------------------------------------------------- auto indent

    /** Clicks Search and waits for the items. @return the rows listed */
    public List<Map<String, String>> searchAutoItems() {
        await("/inventory/auto-indent/items", () -> button(main(), "Search").click(click()));
        page.waitForTimeout(1500);
        return readRows(itemTable());
    }

    // ---------------------------------------------------------------- write steps

    /** WRITE: creates a real indent. Only when the write steps are approved. @return the messages / dialog text shown */
    public String save(String buttonName) {
        if (!writesApproved()) throw new IllegalStateException("write steps are not approved");
        clearMessages();
        button(main(), buttonName).click(click());
        return String.join("; ", messages(15000));
    }

    /** Text of a dialog shown after Save (the indent number), closed with OK; "" when none appears. Not confirmed on L2. */
    public String takeIndentNumberDialog() {
        Locator box = page.locator("[role=dialog],[role=alertdialog]").filter(new Locator.FilterOptions().setHasText(Pattern.compile("indent", Pattern.CASE_INSENSITIVE))).last();
        try { box.waitFor(new Locator.WaitForOptions().setTimeout(10000)); } catch (Exception none) { return ""; }
        String text = box.innerText().replaceAll("\\s+", " ").trim();
        try { button(box, "OK").click(click()); } catch (Exception none) { return text + " (no OK button)"; }
        return text;
    }
}
