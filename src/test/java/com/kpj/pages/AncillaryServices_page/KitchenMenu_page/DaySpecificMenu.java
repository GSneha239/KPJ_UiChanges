package com.kpj.pages.AncillaryServices_page.KitchenMenu_page;

import com.kpj.pages.ModuleScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** Ancillary Services &gt; Kitchen &amp; Menu &gt; Day Specific Menu. */
public class DaySpecificMenu extends ModuleScreen {

    public String meal = "", day = "", validTill = "", food = "";

    public DaySpecificMenu(Page page) { super(page, "Ancillary Services", "Kitchen & Menu", "Day Specific Menu", "/ancillary/day-specific-menu"); }

    @Override
    protected Locator button(String text) { return super.button(text.equals("Add") ? "Add Menu" : text); }

    /** One menu for one future date: a second menu for the same meal, day and dates is refused, so the date is random. */
    public String fill() {
        problems.clear();
        LocalDate date = LocalDate.now().plusDays(60 + ThreadLocalRandom.current().nextInt(660));
        day = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        validTill = DateTimeFormatter.ofPattern("dd/MM/yyyy").format(date);
        List<String> meals = page.locator("#dsmMt option").allTextContents(), foods = page.locator("#dsmFi option").allTextContents();
        if (meals.size() < 2 || foods.size() < 2) { problems.add("Meal Type or Food Item has no entry to select"); return ""; }
        meal = meals.get(meals.size() - 1).trim();
        food = foods.get(1).trim();
        choose("dsmMt", meal, "Meal Type");
        choose("dsmDay", day, "Day");
        pickDate("dsmVf", date, "Valid From");
        pickDate("dsmVt", date, "Valid To");
        type("dsmSi", "Automation menu", "Special Instruction");
        choose("dsmFi", food, "Food Item");
        page.waitForTimeout(500);
        return "Meal Type " + meal + ", Day " + day + ", Valid From and Valid To " + validTill + ", Food Item " + food;
    }

    @Override
    public String findSavedRow() {
        for (int i = 0; i < 6; i++) {
            // the search box finds the meal; the day and date tell the saved menu from the others
            choose("dsmMt", meal, "Meal Type");
            choose("dsmDay", day, "Day");
            for (String row : searchInTable(validTill)) if (row.contains(meal) && row.contains(day) && row.contains(validTill)) return row;
            page.waitForTimeout(1000);
        }
        return "";
    }

    /** Opens View of the first listed menu and returns what it shows. */
    public String view() {
        problems.clear();
        click(press("View Menu Details").first(), "View");
        page.waitForTimeout(1500);
        try { return dialog().innerText(new Locator.InnerTextOptions().setTimeout(8000)).replaceAll("\\s+", " ").trim(); }
        catch (Exception e) { problems.add("the menu details did not open"); return ""; }
    }
}
