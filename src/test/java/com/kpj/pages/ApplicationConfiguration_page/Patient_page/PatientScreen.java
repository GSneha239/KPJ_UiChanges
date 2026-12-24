package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Pattern;

/** Shared behaviour of the Application Configuration &gt; Patient screens that have their own form in the redesigned nHIS UI. */
public class PatientScreen extends MasterScreen {

    public PatientScreen(Page page, String menuQuery, String path) { super(page, menuQuery, path); }

    @Override
    protected Locator searchBox() { return page.locator("main input[aria-label='Filter Code'], main input[aria-label='Search the list']").last(); }

    private static Pattern exactly(String text) { return Pattern.compile("^\\s*" + text + "\\s*$"); }

    /** Selects {@code text} in a list that allows several entries. */
    protected void selectInMultiList(String id, String text, String what) {
        Locator list = page.locator("p-multiselect:has(#" + id + ")").first();
        try {
            if (list.innerText().contains(text)) return;
            list.locator(".p-multiselect-label-container").click(new Locator.ClickOptions().setTimeout(8000));
            page.locator("li[role=option]").filter(new Locator.FilterOptions().setHasText(exactly(text))).first().click(new Locator.ClickOptions().setTimeout(15000));
            page.keyboard().press("Escape");
            page.waitForTimeout(500);
            if (!list.innerText().contains(text)) problems.add(what + " does not show \"" + text + "\" after selecting it");
        } catch (Exception e) { problems.add(what + " \"" + text + "\" could not be selected"); }
    }

    /** Types {@code text} into a box that suggests entries and selects the first one. */
    protected String suggestion(String id, String text, String what) {
        try {
            page.locator("#" + id).fill("", new Locator.FillOptions().setTimeout(8000));
            page.locator("#" + id).pressSequentially(text);
            Locator option = page.locator("main [role=option]:visible").first();
            option.waitFor(new Locator.WaitForOptions().setTimeout(20000));
            String chosen = option.innerText().replaceAll("\\s+", " ").trim();
            option.click();
            page.waitForTimeout(700);
            return chosen;
        } catch (Exception e) { problems.add(what + " shows no entry for \"" + text + "\""); return ""; }
    }

    /** Selects the first real entry of a plain dropdown. */
    protected String chooseFirst(String id, String what) {
        try {
            Locator first = page.locator("#" + id + " option").nth(1);
            first.waitFor(new Locator.WaitForOptions().setState(com.microsoft.playwright.options.WaitForSelectorState.ATTACHED).setTimeout(15000));
            String label = first.textContent().trim();
            choose(id, label, what);
            return label;
        } catch (Exception e) { problems.add("the " + what + " list is empty"); return ""; }
    }

    /** Selects the checkbox with this label. */
    protected void selectBox(String label) {
        try { page.locator("main label").filter(new Locator.FilterOptions().setHasText(exactly(label))).locator("input").first().check(new Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add(label + " could not be selected"); }
    }

    /** Clicks Add for a line of the form and checks that it is listed. */
    protected void addLine(String expected, String what) {
        try {
            button("Add").click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(800);
        } catch (Exception e) { problems.add(what + " could not be added"); }
        if (tableRows().stream().noneMatch(r -> r.contains(expected) && !r.startsWith("No "))) problems.add(what + " is not listed after clicking Add");
    }
}
