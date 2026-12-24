package com.kpj.tests.AncillaryServices_page.KitchenMenu_page;

import com.kpj.tests.ModuleFlow;

/** Ancillary Services &gt; Kitchen &amp; Menu &gt; Day Specific Menu: saves a menu for one future date and finds it in the table. */
public class DaySpecificMenu extends ModuleFlow {

    public DaySpecificMenu() { super("AncillaryServices_KitchenMenu_DaySpecificMenu"); }

    public static void main(String[] args) { DaySpecificMenu t = new DaySpecificMenu(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Ancillary Services - Kitchen & Menu - Day Specific Menu", "Ancillary Services > Kitchen & Menu > Day Specific Menu",
                "Add a menu for one future date, find it in the table and check its food item. Saves a real menu.");
        signIn();
        com.kpj.pages.AncillaryServices_page.KitchenMenu_page.DaySpecificMenu menu = new com.kpj.pages.AncillaryServices_page.KitchenMenu_page.DaySpecificMenu(page);
        if (!open(menu) || !add(menu, "Click Add Menu")) return;
        if (!fillAndSubmit(menu, "the menu details", menu::fill, "Save")) return;

        String row = menu.findSavedRow();
        if (!check(menu, "Verify entered data is stored in the table", "Select the meal type and day, and search Valid Till " + menu.validTill + " in the table's search box", "The saved menu is listed", !row.isEmpty(),
                "Found in the table: " + row, "The menu was not found in the table.")) return;
        String shown = menu.view();
        boolean food = check(menu, "Verify the food item of the menu", "Click View on the menu", "The food item selected is shown", shown.contains(menu.food), "The menu shows " + menu.food, "The menu shows \"" + shown + "\".");
        addSummary("Menu", menu.meal + ", " + menu.day + ", " + menu.validTill);
        if (food) addSummary("Result", "Saved and found in the table");
    }
}
