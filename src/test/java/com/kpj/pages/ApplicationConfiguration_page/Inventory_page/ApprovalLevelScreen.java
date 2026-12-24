package com.kpj.pages.ApplicationConfiguration_page.Inventory_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** The PR and PO Approval Level masters: one amount band (Min, Max) per level. All five levels are already set up, so a band can only be edited. */
public class ApprovalLevelScreen extends MasterScreen {

    /** The highest band: raising its Max by 1 does not touch the other levels. */
    public static final String LEVEL = "Approval Level 5";

    public ApprovalLevelScreen(Page page, String menuQuery, String path) { super(page, menuQuery, path); }

    /** The Max shown in the table for {@link #LEVEL}, or -1 when the level is not listed. */
    public double storedMax() {
        for (String row : searchInTable(LEVEL)) {
            String[] cells = row.split(" \\| ");
            if (cells.length > 2 && cells[0].equals(LEVEL)) return Double.parseDouble(cells[2].replace(",", ""));
        }
        problems.add(LEVEL + " was not found in the table");
        return -1;
    }

    /** Clicks Edit on {@link #LEVEL} and enters {@code max}. */
    public void enterMax(double max) {
        problems.clear();
        searchInTable(LEVEL);
        try {
            page.locator("main .ag-row, main tbody tr").filter(new Locator.FilterOptions().setHasText(LEVEL)).first()
                    .locator("button, a").filter(new Locator.FilterOptions().setHasText("Edit")).first().click(new Locator.ClickOptions().setTimeout(8000));
            button("Update").waitFor(new Locator.WaitForOptions().setTimeout(10000));
        } catch (Exception e) { problems.add(LEVEL + " could not be opened for editing"); return; }
        type("al-max", String.format("%.0f", max), "Max");
    }

    /** Opens another screen and comes back, so the table is read from the server again. */
    public boolean reload() {
        new MasterScreen(page, "Franchise Master", "/inventory/config/franchise").navigateViaMenu();
        return navigateViaMenu();
    }
}
