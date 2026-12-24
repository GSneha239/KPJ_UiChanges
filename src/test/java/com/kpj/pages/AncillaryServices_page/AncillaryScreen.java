package com.kpj.pages.AncillaryServices_page;

import com.microsoft.playwright.FileChooser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.nio.file.Path;
import java.util.regex.Pattern;

/**
 * Shared L2 behaviour of the Ancillary Services screens that sit directly under the menu or under the Dialysis, NABH and CRM groups:
 * menu navigation, fields by their label, popups, the common Patient Search popup and the save message.
 */
public abstract class AncillaryScreen extends MaintenanceScreen {

    protected AncillaryScreen(Page page) { super(page); }

    /** Sidebar group under Ancillary Services; "" when the screen is listed directly under Ancillary Services. */
    @Override
    protected String menuGroup() { return ""; }

    @Override
    public String open() {
        Locator link = page.locator("nav a[href='" + routePath() + "']:visible").first();
        Locator toggle = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu"));
        try { toggle.first().waitFor(new Locator.WaitForOptions().setTimeout(45000)); }
        catch (Exception e) { return "the application header did not appear (" + firstLine(e) + ")"; }
        String why = "";
        for (int attempt = 1; attempt <= 3; attempt++) {
            if (onList()) return "";
            try {
                if (!link.isVisible()) {
                    if (!menuButton("Ancillary Services").isVisible()) { toggle.first().click(click()); page.waitForTimeout(700); }
                    if (!link.isVisible()) { menuButton("Ancillary Services").click(click()); page.waitForTimeout(700); }
                    if (!link.isVisible() && !menuGroup().isEmpty()) {
                        if (!menuButton(menuGroup()).isVisible()) { menuButton("Ancillary Services").click(click()); page.waitForTimeout(700); }
                        menuButton(menuGroup()).click(click());
                        page.waitForTimeout(700);
                    }
                }
                link.click(click());
            } catch (Exception e) { why = "the menu could not be used (" + firstLine(e) + ")"; continue; }
            if (waitForList(45000)) { page.waitForTimeout(2000); return ""; }
            why = "after the click the screen is " + page.url();
        }
        return why;
    }

    // ---------------------------------------------------------------- controls

    private static Pattern exactly(String text) {
        return Pattern.compile("^\\s*" + jsLiteral(text) + "\\s*\\*?\\s*$", Pattern.CASE_INSENSITIVE);
    }

    public Locator textbox(String name) {
        return main().getByRole(AriaRole.TEXTBOX, new Locator.GetByRoleOptions().setName(exactly(name))).first();
    }

    /** Clears the box and types. @return what it then holds, or "" when it could not be filled */
    public String fill(Locator box, String text) {
        try {
            box.click(click());
            box.press("Control+a");
            box.pressSequentially(text, new Locator.PressSequentiallyOptions().setDelay(15));
            page.waitForTimeout(200);
            return box.inputValue();
        } catch (Exception e) { return ""; }
    }

    public boolean clickButton(Locator scope, String name) {
        try { button(scope, name).first().click(click()); } catch (Exception e) { return false; }
        page.waitForTimeout(1500);
        return true;
    }

    public boolean has(String buttonName) {
        try { return button(main(), buttonName).first().isVisible(); } catch (Exception e) { return false; }
    }

    public boolean tab(String name) {
        try { main().getByRole(AriaRole.TAB, new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*" + jsLiteral(name)))).first().click(click()); }
        catch (Exception e) { return false; }
        page.waitForTimeout(800);
        return true;
    }

    /** The popup on top. */
    public Locator dialog() { return page.getByRole(AriaRole.DIALOG).last(); }

    public boolean dialogOpen(int timeoutMs) {
        try { dialog().waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs)); return true; } catch (Exception e) { return false; }
    }

    public boolean closeDialog() {
        try {
            Locator close = dialog().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*(Close|Cancel)\\s*$", Pattern.CASE_INSENSITIVE)));
            if (close.count() > 0) close.last().click(click()); else page.keyboard().press("Escape");
        } catch (Exception e) { page.keyboard().press("Escape"); }
        page.waitForTimeout(800);
        return true;
    }

    /** WRITE: clicks the button, answers Yes to a confirmation. @return the messages shown */
    public String submit(Locator scope, String name) {
        clearMessages();
        try { button(scope, name).last().click(click()); } catch (Exception e) { return "The " + name + " button could not be clicked (" + firstLine(e) + ")"; }
        Locator ask = page.getByRole(AriaRole.ALERTDIALOG).last();
        try {
            ask.waitFor(new Locator.WaitForOptions().setTimeout(2500));
            button(ask, "Yes").click(click());
        } catch (Exception none) { }
        return feedback(15000);
    }

    /** Attaches a file through the button that opens the file chooser. */
    public boolean attach(Locator scope, String buttonName, Path file) {
        try {
            FileChooser c = page.waitForFileChooser(new Page.WaitForFileChooserOptions().setTimeout(8000), () -> button(scope, buttonName).first().click(click()));
            c.setFiles(file);
            page.waitForTimeout(1000);
            return true;
        } catch (Exception e) { return false; }
    }

    // ---------------------------------------------------------------- lists

    /** Types into the list's own search box (when there is one) and tells whether the list shows {@code text}. */
    public boolean listContains(String text) {
        try {
            Locator find = main().getByRole(AriaRole.SEARCHBOX).first();
            if (find.count() > 0 && find.isVisible()) { find.fill(text); page.waitForTimeout(1500); }
            return main().innerText().toLowerCase().contains(text.toLowerCase());
        } catch (Exception e) { return false; }
    }

    // ---------------------------------------------------------------- Patient Search popup

    /**
     * Opens the Patient Search popup with the button {@code opener} and selects a patient: the given MRN, or the first patient registered
     * in the popup's default date range. @return the MRN selected, or "" when none could be selected
     */
    public String searchPatient(String opener, String mrn) {
        try {
            main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*" + jsLiteral(opener) + "\\s*$", Pattern.CASE_INSENSITIVE))).first().click(click());
            Locator d = dialog();
            d.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Search").setExact(true)).waitFor(new Locator.WaitForOptions().setTimeout(15000));
            if (mrn != null && !mrn.isBlank()) fill(d.getByRole(AriaRole.TEXTBOX, new Locator.GetByRoleOptions().setName("MRN").setExact(true)).first(), mrn);
            else d.getByLabel("Filter by Reg Date").first().click(click());
            d.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Search").setExact(true)).click(click());
            Locator pick = d.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^Select \\S"))).first();
            pick.waitFor(new Locator.WaitForOptions().setTimeout(30000));
            String name = String.valueOf(pick.getAttribute("aria-label"));
            if (name.equals("null")) name = pick.innerText();
            pick.click(click());
            page.waitForTimeout(4000);
            return name.replaceFirst("^\\s*Select\\s+", "").trim();
        } catch (Exception e) {
            if (page.getByRole(AriaRole.DIALOG).count() > 0) closeDialog();
            return "";
        }
    }
}
