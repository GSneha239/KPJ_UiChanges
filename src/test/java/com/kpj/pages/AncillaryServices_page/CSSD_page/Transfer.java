package com.kpj.pages.AncillaryServices_page.CSSD_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Issue To Store List</b> ("Transfer") in the redesigned application
 * ({@code /inventory/issue-to-store/cssd}, form {@code .../new}).
 *
 * <p>Confirmed on L2 (23/12/2026) without saving: the list filters and rows, the Item details panel, New, the store drop-downs, the urgent
 * indent alert, Get indent, the four grids of the Item search dialog and the item row added to the form. Save was never clicked. The dialog's
 * <b>Mark unavailable</b> and <b>Mark close</b> buttons change data and are never clicked.</p>
 */
public class Transfer extends CssdScreen {

    public static final String ROUTE = "/inventory/issue-to-store/cssd";

    public Transfer(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }

    @Override
    protected boolean listShown() { return button(main(), "Search").isVisible() && dateBox("From date").isVisible(); }

    // ---------------------------------------------------------------- list

    private Locator table(Locator scope, int index) { return scope.locator("table").nth(index); }

    public List<Map<String, String>> searchList() {
        await("/inventory/issue-to-store/transfers", () -> button(main(), "Search").click(click()));
        page.waitForTimeout(1500);
        return readRows(table(main(), 0));
    }

    /** Double-clicks the first transfer. @return the rows of the Item details panel */
    public List<Map<String, String>> openFirstTransfer() {
        table(main(), 0).locator("tbody tr").first().locator("td").nth(1).dblclick();
        page.waitForTimeout(3000);
        return readRows(table(main(), 1));
    }

    public Locator printButton() { return button(main(), "Print"); }

    public void print() { printButton().click(click()); }

    // ---------------------------------------------------------------- new transfer

    public boolean openNew() {
        try {
            main().getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("New").setExact(true)).first().click(click());
            button(main(), "Get indent").waitFor(new Locator.WaitForOptions().setTimeout(30000));
        } catch (Exception e) { return false; }
        page.waitForTimeout(1500);
        return true;
    }

    /** Closes the "Urgent Indent(s) Received" alert when it is shown. */
    public boolean closeUrgentAlert() {
        Locator box = page.locator("[role=dialog],[role=alertdialog]").filter(new Locator.FilterOptions().setHasText("Urgent Indent")).last();
        try { box.waitFor(new Locator.WaitForOptions().setTimeout(3000)); } catch (Exception none) { return false; }
        button(box, "Close").last().click(click());
        page.waitForTimeout(500);
        return true;
    }

    private Locator dialog() { return page.getByRole(AriaRole.DIALOG).filter(new Locator.FilterOptions().setHasText("Item search")).last(); }

    public boolean openGetIndent() {
        try {
            button(main(), "Get indent").click(click());
            dialog().waitFor(new Locator.WaitForOptions().setTimeout(15000));
        } catch (Exception e) { return false; }
        page.waitForTimeout(800);
        return true;
    }

    public List<Map<String, String>> searchIndents() {
        await("/inventory/issue-to-store/indents", () -> button(dialog(), "Search").click(click()));
        page.waitForTimeout(1500);
        return readRows(table(dialog(), 0));
    }

    private void toggle(int grid, String label, boolean on) {
        Locator box = table(dialog(), grid).getByRole(AriaRole.CHECKBOX, new Locator.GetByRoleOptions().setName(label).setExact(true)).first();
        if (box.isChecked() != on) box.click(click());
        page.waitForTimeout(2500);
    }

    public List<Map<String, String>> tickIndent(String number, boolean on) {
        toggle(0, "Select " + number, on);
        return readRows(table(dialog(), 1));
    }

    public List<Map<String, String>> tickItem(String itemName, boolean on) {
        toggle(1, "Select " + itemName, on);
        return readRows(table(dialog(), 2));
    }

    public String dialogIssuingStore() { return chosen(dialog(), "Issuing store"); }

    public String pickDialogIssuingStore(String store) { return pick(dialog(), "Issuing store", store); }

    /** Ticks "Use" on the selected batch of the item. @return the rows of the Selected item grid */
    public List<Map<String, String>> useSelected(String itemName) {
        List<Map<String, String>> rows = readRows(table(dialog(), 3));
        if (!rows.isEmpty()) toggle(3, "Use " + itemName, true);
        return rows;
    }

    public boolean clickOk() {
        button(dialog(), "OK").click(click());
        try { dialog().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN).setTimeout(10000)); } catch (Exception e) { return false; }
        page.waitForTimeout(800);
        return true;
    }

    // ---------------------------------------------------------------- form

    public List<Map<String, String>> formItems() { return readRows(table(main(), 0)); }

    public String enterTransferQty(String itemName, String qty) {
        Locator box = table(main(), 0).locator("input[aria-label$=\"of " + itemName.replace("\"", "\\\"") + "\"]").first();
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

    /** WRITE: creates a real store transfer. Only when the write steps are approved. @return the messages shown */
    public String save() {
        if (!writesApproved()) throw new IllegalStateException("write steps are not approved");
        clearMessages();
        button(main(), "Save").last().click(click());
        return String.join("; ", messages(15000));
    }
}
