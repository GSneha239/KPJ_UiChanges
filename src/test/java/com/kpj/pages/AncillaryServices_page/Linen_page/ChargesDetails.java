package com.kpj.pages.AncillaryServices_page.Linen_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.Map;

/**
 * Ancillary Services &gt; Linen &gt; Linen Item Master &gt; <b>Charges Details</b> tab: list (AG grid, Add), tabs Item Details / Charges Details,
 * a plain table (View, Category, Charges), Category select, Charges box, Add, Modify, Save, Back. Inspected on L2 23/12/2026.
 */
public class ChargesDetails extends LinenScreen {

    public static final String ROUTE = "/ancillary/linen-item-master";

    public ChargesDetails(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }

    /** Opens the first listed item. @return its row text, or "" when the list is empty */
    public String openFirstItem() {
        if (rowCount(0) == 0) return "";
        Locator row = main().locator(GRID + " .ag-row[row-index='0']");
        String text = row.first().innerText().replaceAll("\\s+", " ").trim();
        row.locator("button, a, [col-id*=dit] *").last().click(click());
        page.waitForTimeout(3000);
        return text;
    }

    public boolean openChargesTab() {
        try { page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName("Charges Details")).click(click()); }
        catch (Exception e) {
            try { button(main(), "Charges Details").click(click()); } catch (Exception e2) { return false; }
        }
        page.waitForTimeout(1500);
        return shown("Charges");
    }

    public java.util.List<String> columns() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String s : main().locator("table thead tr").first().locator("th,td").allInnerTexts()) if (!s.isBlank()) out.add(s.trim());
        return out;
    }

    /** {Category, Charges} of each listed row. */
    public java.util.List<String[]> charges() {
        java.util.List<String[]> out = new java.util.ArrayList<>();
        for (Map<String, String> r : tableRows(0)) out.add(new String[]{r.getOrDefault("category", ""), r.getOrDefault("charges", "")});
        return out;
    }

    public String add() {
        clearMessages();
        button(main(), "Add").first().click(click());
        return feedback(4000);
    }

    public boolean view(int row) {
        try { main().locator("table tbody tr").nth(row).locator("button, a").first().click(click()); } catch (Exception e) { return false; }
        page.waitForTimeout(800);
        return true;
    }
}
