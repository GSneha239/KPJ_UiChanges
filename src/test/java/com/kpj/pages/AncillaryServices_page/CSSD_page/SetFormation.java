package com.kpj.pages.AncillaryServices_page.CSSD_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Kit Formation</b> ("Set Formation") in the redesigned application ({@code /ancillary/cssd/kit-formation},
 * entry form {@code .../new}).
 *
 * <p>Confirmed on L2 (23/12/2026) without saving: Add, Store / Group Name drop-downs, item search suggestions, the "Batch List" dialog
 * (a click uses the batch, Close shuts it) and the filled item fields. Choosing a group reloads the items of its last formation.
 * Save was never clicked, so what follows a Save (confirmation, message, return to the list) is <b>not confirmed</b>.</p>
 */
public class SetFormation extends CssdScreen {

    public static final String ROUTE = "/ancillary/cssd/kit-formation";

    public SetFormation(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }

    public List<Map<String, String>> searchList() {
        await("/ancillary/cssd/[a-z-]+/(list|sets)", () -> button(main(), "Search").click(click()));
        page.waitForTimeout(1500);
        return gridRows();
    }

    public boolean openForm() {
        try {
            button(main(), "Add").click(click());
            page.waitForURL(Pattern.compile(".*" + ROUTE + "/new.*"), new Page.WaitForURLOptions().setTimeout(30000));
            selectByLabel("Store").waitFor(new Locator.WaitForOptions().setTimeout(30000));
        } catch (Exception e) { return false; }
        page.waitForTimeout(1500);
        return true;
    }

    public String selectStore(String name) {
        String s = chooseOption(selectByLabel("Store"), name);
        page.waitForTimeout(2000);
        return s;
    }

    public List<String> groupNames() {
        List<String> out = new ArrayList<>();
        for (String s : selectByLabel("Group Name").locator("option").allTextContents()) if (!s.matches("(?i)\\s*-+\\s*select\\s*-+\\s*")) out.add(s.trim());
        return out;
    }

    public String selectGroup(String name) {
        String s = chooseOption(selectByLabel("Group Name"), name);
        page.waitForTimeout(3000);   // the items of the group's last formation are loaded
        return s;
    }

    /** Items in "List of Set Information", read from its "N item(s)" count. */
    public int setItemCount() {
        Matcher m = Pattern.compile("List of Set Information\\s*(\\d+)\\s*item").matcher(main().innerText().replaceAll("\\s+", " "));
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    private Locator itemBox() { return main().getByRole(AriaRole.COMBOBOX, new Locator.GetByRoleOptions().setName(Pattern.compile("^Item Name"))).first(); }

    /** Types the search term. @return the suggestions offered */
    public List<String> typeItem(String term) {
        itemBox().click(click());
        itemBox().press("Control+a");
        itemBox().pressSequentially(term, new Locator.PressSequentiallyOptions().setDelay(100));
        try { page.getByRole(AriaRole.OPTION).filter(new Locator.FilterOptions().setHasText(Pattern.compile(Pattern.compile("[^A-Za-z0-9 ]").matcher(term).replaceAll(""), Pattern.CASE_INSENSITIVE)))
                .first().waitFor(new Locator.WaitForOptions().setTimeout(8000)); }
        catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(500);
        List<String> out = new ArrayList<>();
        for (String s : page.locator("[role=listbox] [role=option]").allInnerTexts()) out.add(s.replaceAll("\\s+", " ").trim());
        return out;
    }

    public void pickSuggestion(int index) {
        page.locator("[role=listbox] [role=option]").nth(index).click(click());
        page.waitForTimeout(2500);
    }

    private Locator dialog() { return page.getByRole(AriaRole.DIALOG).first(); }

    public boolean batchListShown() { return dialog().isVisible() && dialog().innerText().contains("Batch"); }

    /** Uses the first batch that has stock and has not expired, then closes the dialog. @return the batch row text, or "" */
    public String useBatch() {
        String used = "";
        Locator rows = dialog().locator("tbody tr");
        for (int i = 0; i < rows.count() && used.isEmpty(); i++) {
            String text = rows.nth(i).innerText().replaceAll("\\s+", " ").trim();
            Matcher m = Pattern.compile("\\b(\\d{2}/\\d{2}/\\d{4})\\b").matcher(text);
            if (m.find() && LocalDate.parse(m.group(1), DateTimeFormatter.ofPattern("dd/MM/yyyy")).isBefore(LocalDate.now())) continue;
            rows.nth(i).locator("td").first().click(click());
            used = text;
            page.waitForTimeout(1000);
        }
        if (dialog().isVisible()) { button(dialog(), "Close").click(click()); page.waitForTimeout(800); }
        return used;
    }

    public String field(String label) { return main().getByLabel(label, new Locator.GetByLabelOptions().setExact(true)).first().inputValue(); }

    /** Adds the item to the form's list (client side only). @return true when the list grew */
    public boolean addItem() {
        int before = setItemCount();
        button(main(), "Add").click(click());
        page.waitForTimeout(1500);
        return setItemCount() > before;
    }

    public String screenText() { return String.join("; ", messages(1500)); }

    /** WRITE: forms the set. Only called when the write steps are approved. @return the messages shown */
    public String save() {
        if (!writesApproved()) throw new IllegalStateException("write steps are not approved");
        clearMessages();
        button(main(), "Save").click(click());
        page.waitForTimeout(1000);
        Locator yes = page.getByRole(AriaRole.DIALOG).getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^(Yes|OK|Confirm|Save)$", Pattern.CASE_INSENSITIVE)));
        if (yes.count() > 0 && yes.first().isVisible()) yes.first().click(click());
        return String.join("; ", messages(5000));
    }
}
