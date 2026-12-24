package com.kpj.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Pattern;

/**
 * Opens a screen of the redesigned nHIS UI the way a user does: module, then group, then screen in the sidebar
 * (for example Application Configuration, Nursing Configuration, Evaluation Master). The menu search box is not used.
 */
public final class SidebarMenu {

    private static final String SEARCH = "input[aria-label='Search menu'], input[placeholder='Search menu']";

    private SidebarMenu() { }

    /** The sidebar name of an Application Configuration group, e.g. "Nursing" is "Nursing Configuration". */
    public static String configurationGroup(String module) {
        if (module.equalsIgnoreCase("Biowaste") || module.equals("Bio Waste")) return "Bio Medical";
        if (module.equals("OTConfiguration")) return "OT Configuration";
        if (module.equals("Diet Nutrition")) return "Diet And Nutrition Configuration";
        if (module.equals("Maintenance") || module.equals("MRD") || module.equals("SDM") || module.endsWith("Configuration")) return module;
        return module + " Configuration";
    }

    /** Expands a module and, when given, a group inside it. */
    public static void expand(Page page, String module, String group) {
        Locator search = page.locator(SEARCH).first();
        if (!search.isVisible()) {
            page.locator("button[aria-label='Toggle menu']").first().click(new Locator.ClickOptions().setTimeout(5000));
            search.waitFor(new Locator.WaitForOptions().setTimeout(5000));
        }
        // a text left in the search box would hide the modules
        if (!search.inputValue().isEmpty()) { search.fill(""); page.waitForTimeout(500); }
        expand(page, module);
        if (group != null && !group.isEmpty()) expand(page, group);
    }

    private static void expand(Page page, String name) {
        // the modules show the number of their screens after the name
        String words = name.replaceAll("[^A-Za-z0-9 ]", ".").trim().replace(" ", "\\s+");
        Locator entry = page.locator("nav button:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + words + "\\s*\\d*\\s*$"))).last();
        entry.waitFor(new Locator.WaitForOptions().setTimeout(10000));
        if (!"true".equals(entry.getAttribute("aria-expanded"))) entry.click(new Locator.ClickOptions().setTimeout(8000));
        page.waitForTimeout(500);
    }

    /** Expands the module and group and clicks the link with this address. */
    public static void open(Page page, String module, String group, String href) {
        expand(page, module, group);
        page.locator("nav a[href='" + href + "']:visible").last().click(new Locator.ClickOptions().setTimeout(8000));
    }

    /** Expands the module and group and clicks the entry whose name starts with {@code name}; false when it is not listed. */
    public static boolean openByName(Page page, String module, String group, String name) {
        expand(page, module, group);
        Locator link = page.locator("nav a[href]:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + name, Pattern.CASE_INSENSITIVE))).first();
        if (link.count() == 0) return false;
        link.click(new Locator.ClickOptions().setTimeout(8000));
        return true;
    }
}
