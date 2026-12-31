package com.kpj.tests.ApplicationConfiguration_page.Equipment_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Equipment &gt; <b>Equipment</b>: the items come from Item Master, so nothing can be added here.
 * Searches an Item Code, verifies the item is listed, opens it with Edit and checks its tabs. Changes no data.
 */
public class Equipment extends MasterSaveFlow {

    public Equipment() { super("ApplicationConfiguration_Equipment_Equipment Item Master"); }

    public static void main(String[] args) {
        Equipment t = new Equipment();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Equipment - Equipment Item Master", "Application Configuration > Equipment > Equipment Item Master",
                "Search an Item Code, verify the item is shown, open it and check its tabs. Changes no data.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Equipment_page.Equipment screen =
                new com.kpj.pages.ApplicationConfiguration_page.Equipment_page.Equipment(page);
        if (!open(screen, "Equipment", "Equipment")) return;
        String item = screen.readFirstItem();
        step(page, "Verify the equipment list is displayed", "Read the first item in the table", "Equipment items are listed",
                item.isEmpty() ? "No equipment items are listed, so there is nothing to search. Please add an equipment item in Item Master first" : "First item: " + item, item.isEmpty() ? "MANUAL" : "PASS");
        if (item.isEmpty()) { addSummary("Result", "No equipment items are available"); return; }
        long others = screen.otherRowsAfterSearch(screen.lastCode);
        String found = screen.findSavedRow();
        boolean ok = !found.isEmpty() && others == 0;
        step(page, "Search the Item Code in the table", "Search the Item Code " + screen.lastCode + " in the table's search box", "Only the searched item is listed",
                found.isEmpty() ? "The item was not found when searching its Item Code" : others > 0 ? others + " other item(s) are still listed after the search" : "Found in the table: " + found, ok ? "PASS" : "FAIL");
        addSummary("Item Code / Name", screen.lastCode + " / " + screen.lastRemark);
        addSummary("Note", "This screen has no Add button; the items come from Item Master. The test does not change the item");
        if (!ok) { addSummary("Result", "FAILED — the search did not work as expected"); return; }
        boolean opened = screen.openItem();
        step(page, "Open the item", "Click Edit on the item", "The details of the same item are shown",
                opened ? "The details of " + screen.lastCode + " (" + screen.lastRemark + ") are shown" : "Problem — " + String.join("; ", screen.problems), opened ? "PASS" : "FAIL");
        if (!opened) { addSummary("Result", "FAILED — the item could not be opened"); return; }
        String tabs = screen.openTabs();
        step(page, "Check the tabs of the item", "Click each tab: " + tabs, "Every tab opens and shows its details",
                screen.ok() ? "Opened: " + tabs : "Problem — " + String.join("; ", screen.problems), screen.ok() ? "PASS" : "FAIL");
        addSummary("Result", screen.ok() ? "The item was found, opened and all tabs are shown" : "FAILED — not every tab opened");
    }
}
