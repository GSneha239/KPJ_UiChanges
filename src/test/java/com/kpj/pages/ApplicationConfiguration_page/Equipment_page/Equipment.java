package com.kpj.pages.ApplicationConfiguration_page.Equipment_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Application Configuration &gt; Equipment &gt; <b>Equipment</b> (menu "Equipment Item Master") in the redesigned nHIS UI.
 * The items come from Item Master, so there is no Add. Edit opens the equipment details of an existing item; the test only
 * reads them and never clicks Update, because the items are not its own.
 */
public class Equipment extends MasterScreen {

    public Equipment(Page page) { super(page, "Equipment Item Master", "/config/app-masters/equipment-item"); }

    /** Remembers the code and name of the first item listed; returns its row, or "" when the list is empty. */
    public String readFirstItem() {
        for (int i = 0; i < 10; i++) {
            for (String row : tableRows()) {
                String[] cells = row.split(" \\| ");
                if (cells.length < 2) continue;
                lastCode = cells[0];
                lastRemark = cells[1];
                return row;
            }
            page.waitForTimeout(1000);
        }
        return "";
    }

    /** Rows left after searching {@code text} that do not contain it. */
    public long otherRowsAfterSearch(String text) { return searchInTable(text).stream().filter(r -> !r.contains(text)).count(); }

    /** Clicks Edit on the searched item; true when its Item Details show the same code and name. */
    public boolean openItem() {
        problems.clear();
        try {
            page.locator("main .ag-row").filter(new Locator.FilterOptions().setHasText(lastCode)).locator("button, a").filter(new Locator.FilterOptions().setHasText("Edit")).first()
                    .click(new Locator.ClickOptions().setTimeout(8000));
            button("Item Details").waitFor(new Locator.WaitForOptions().setTimeout(15000));
            page.locator("main").getByText(lastCode).first().waitFor(new Locator.WaitForOptions().setTimeout(15000));
            page.waitForTimeout(800);
            if (!page.locator("main").innerText().contains(lastRemark)) problems.add("the Item Name \"" + lastRemark + "\" is not shown in the details");
        } catch (Exception e) { problems.add("the details of the item did not open"); }
        return ok();
    }

    /** Opens every other tab of the item and checks that its own section is shown; returns the tabs that opened. */
    public String openTabs() {
        problems.clear();
        Map<String, String> tabs = new LinkedHashMap<>();
        tabs.put("Details", "Equipment Details");
        tabs.put("Check List", "Functional Check List");
        tabs.put("Insurance / AMC / SLA Details", "Insurance Details");
        tabs.put("Peripheral Details", "Item Name");
        for (Map.Entry<String, String> tab : tabs.entrySet()) {
            try {
                button(tab.getKey()).click(new Locator.ClickOptions().setTimeout(8000));
                page.locator("main").getByText(tab.getValue()).first().waitFor(new Locator.WaitForOptions().setTimeout(10000));
                page.waitForTimeout(500);
            } catch (Exception e) { problems.add("the " + tab.getKey() + " tab did not open"); }
        }
        return String.join(", ", tabs.keySet());
    }
}
