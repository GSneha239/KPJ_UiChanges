package com.kpj.pages.AncillaryServices_page;

import com.kpj.pages.AncillaryServices_page.Linen_page.LinenScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Shared L2 behaviour of the Equipment Asset and General Maintenance screens: menu navigation, fields found by their visible label
 * (most date boxes are not linked to their label), tables and grids. Field, table and save helpers come from the Linen / CSSD bases.
 */
public abstract class MaintenanceScreen extends LinenScreen {

    protected MaintenanceScreen(Page page) { super(page); }

    /** The sidebar group under Ancillary Services, exactly as shown. */
    protected abstract String menuGroup();

    /**
     * Save / Submit create real records. They are ON by default on the L2 test site (nhistestl2) and OFF on every other address;
     * -Dmaintenance.allowWrites=true|false or MAINTENANCE_ALLOW_WRITES=true|false overrides.
     */
    public static boolean allowWrites() {
        String v = System.getProperty("maintenance.allowWrites");
        if (v == null || v.isBlank()) v = System.getenv("MAINTENANCE_ALLOW_WRITES");
        if (v != null && !v.isBlank()) return "true".equalsIgnoreCase(v.trim());
        return com.kpj.core.DevHisBase.BASE.contains("//nhistestl2.");
    }

    @Override
    public String open() {
        Locator link = page.locator("a[href='" + routePath() + "']").first();
        Locator toggle = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu"));
        try { toggle.first().waitFor(new Locator.WaitForOptions().setTimeout(45000)); }
        catch (Exception e) { return "the application header did not appear (" + firstLine(e) + ")"; }
        String why = "";
        for (int attempt = 1; attempt <= 3; attempt++) {
            if (onList()) return "";
            try {
                if (!link.isVisible()) {
                    if (!menuButton("Ancillary Services").isVisible()) { toggle.first().click(click()); page.waitForTimeout(600); }
                    if (!menuButton(menuGroup()).isVisible()) { menuButton("Ancillary Services").click(click()); page.waitForTimeout(600); }
                    if (!link.isVisible()) { menuButton(menuGroup()).click(click()); page.waitForTimeout(600); }
                }
                link.click(click());
            } catch (Exception e) { why = "the menu could not be used (" + firstLine(e) + ")"; continue; }
            if (waitForList(45000)) { page.waitForTimeout(2000); return ""; }
            why = "after the click the screen is " + page.url();
        }
        return why;
    }

    // ---------------------------------------------------------------- fields by label

    private Locator labelOf(String label) {
        return main().locator("label").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^\\s*" + jsLiteral(label) + "\\s*\\*?\\s*$", Pattern.CASE_INSENSITIVE))).first();
    }

    /** The text box / text area that belongs to the label. */
    public Locator input(String label) {
        return labelOf(label).locator("xpath=ancestor::*[.//input or .//textarea][1]").locator("input,textarea").first();
    }

    public boolean hasField(String label) { return labelOf(label).count() > 0 && labelOf(label).isVisible(); }

    /** @return what the box holds afterwards, or "" when it could not be filled */
    public String enter(String label, String text) {
        try {
            Locator b = input(label);
            b.click(click());
            b.press("Control+a");
            b.pressSequentially(text, new Locator.PressSequentiallyOptions().setDelay(30));
            b.press("Tab");
            page.keyboard().press("Escape");
            page.waitForTimeout(300);
            return b.inputValue();
        } catch (Exception e) { return ""; }
    }

    /** Fills a time box (HH:mm). */
    public String time(Locator box, String hhmm) {
        try { box.fill(hhmm); page.waitForTimeout(200); return box.inputValue(); } catch (Exception e) { return ""; }
    }

    // ---------------------------------------------------------------- drop-downs

    /** The options of the native drop-down, without the "-Select-" entry. Waits a moment for a list that depends on an earlier choice. */
    public List<String> realOptions(String label) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < 6 && out.isEmpty(); i++) {
            try { for (String s : options(label)) if (!s.isBlank() && !s.matches("(?i)-*\\s*select\\s*-*")) out.add(s); }
            catch (Exception e) { return out; }
            if (out.isEmpty()) page.waitForTimeout(500);
        }
        return out;
    }

    /** Chooses {@code wanted} when offered, otherwise the option at {@code index}. @return the chosen text, or "" when none */
    public String chooseAny(String label, String wanted, int index) {
        List<String> o = realOptions(label);
        if (o.isEmpty()) return "";
        String pick = wanted != null && o.contains(wanted) ? wanted : o.get(Math.min(index, o.size() - 1));
        return choose(label, pick);
    }

    /** The same for the searchable (pop-up list) drop-downs. */
    public String pickAny(String label, int index) {
        try {
            List<String> o = dropdownOptions(label);
            if (o.isEmpty()) return "";
            String name = o.get(Math.min(index, o.size() - 1));
            return pick(label, name).isEmpty() ? name : "";
        } catch (Exception e) { page.keyboard().press("Escape"); return ""; }
    }

    // ---------------------------------------------------------------- buttons, lists

    /** Clicks a button and waits for the address to change to one that ends with {@code suffix}. */
    public boolean openForm(String buttonName, String suffix) {
        try { main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile(buttonName, Pattern.CASE_INSENSITIVE))).first().click(click()); }
        catch (Exception e) { return false; }
        for (int i = 0; i < 40 && !route().endsWith(suffix); i++) page.waitForTimeout(500);
        page.waitForTimeout(2000);
        return route().endsWith(suffix);
    }

    public void search() { press("Search"); page.waitForTimeout(1500); }

    /** Data rows of the n-th plain table (message rows left out). */
    public int dataRows(int table) {
        try { return tableRows(table).size(); } catch (Exception e) { return 0; }
    }
}
