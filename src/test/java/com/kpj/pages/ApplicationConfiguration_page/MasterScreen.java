package com.kpj.pages.ApplicationConfiguration_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.SidebarMenu;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Shared behaviour of the simple master screens in the redesigned nHIS UI: open from the sidebar module by module,
 * fill, submit, read the toast, and search the saved record in the table's own filter box.
 *
 * <p>Two designs exist: {@code /masters/common/*} has the form on the list page and a "Filter Code" box;
 * {@code /config/app-masters/*} has an Add button, a {@code /new} form and a "Search the list" box.</p>
 */
public class MasterScreen extends BasePage {

    /** Lists of ~8,000 options freeze the page for several seconds while they are drawn. */
    private static final int LARGE_LIST_MS = 45000;

    private final String menuQuery;
    private final String path;
    private String module;

    public final List<String> problems = new ArrayList<>();
    public String lastCode = "", lastRemark = "", lastToast = "";
    public byte[] toastPng;

    public MasterScreen(Page page, String menuQuery, String path) {
        super(page);
        this.menuQuery = menuQuery;
        this.path = path;
        // the folder is named after the module: "BloodBank_page" is "Blood Bank"
        this.module = getClass().getPackageName().replaceAll(".*\\.", "").replace("_page", "").replaceAll("(?<=[a-z])(?=[A-Z])", " ");
    }

    /** The module under Application Configuration, when it differs from the folder of the script. */
    public void module(String name) { module = name; }

    public boolean ok() { return problems.isEmpty(); }

    public boolean navigateViaMenu() {
        problems.clear();
        try {
            SidebarMenu.open(page, "Application Configuration", SidebarMenu.configurationGroup(module), path);
        } catch (Exception e) {
            System.out.println("MasterScreen.navigateViaMenu: " + e.getMessage());
            problems.add("\"" + menuQuery + "\" is not listed under Application Configuration, " + SidebarMenu.configurationGroup(module) + " for this login");
            return false;
        }
        waitUntilOnScreen();
        page.waitForTimeout(1200);
        return onScreen();
    }

    public boolean onScreen() { return page.url().replaceAll("[?#].*$", "").endsWith(path); }

    public String currentScreen() { return page.url(); }

    /** The login has no right to this screen; the app shows "You do not have access to this screen". */
    public boolean accessDenied() { return page.url().replaceAll("[?#].*$", "").endsWith("/forbidden"); }

    private void waitUntilOnScreen() { for (int i = 0; i < 60 && !onScreen() && !accessDenied(); i++) page.waitForTimeout(250); }

    public boolean clickAdd() {
        problems.clear();
        try {
            button("Add").click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForURL(Pattern.compile(Pattern.quote(path) + "/new"), new Page.WaitForURLOptions().setTimeout(15000));
            page.locator("main form, main .p-select, main input").first().waitFor(new Locator.WaitForOptions().setTimeout(10000));
            page.waitForTimeout(800);
        } catch (Exception e) { problems.add("the Add form did not open"); }
        return ok();
    }

    protected Locator button(String text) {
        return page.locator("main button, main a").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + text + "\\s*$"))).first();
    }

    protected void type(String id, String value, String what) {
        Locator box = page.locator("#" + id);
        try {
            box.fill(value, new Locator.FillOptions().setTimeout(8000));
            if (!value.equals(box.inputValue())) problems.add(what + " shows \"" + box.inputValue() + "\" instead of \"" + value + "\"");
        } catch (Exception e) { problems.add(what + (box.count() > 0 && box.isDisabled() ? " is locked on the form, so nothing can be entered" : " could not be entered")); }
    }

    /** Opens the list, searches it for {@code text} when it has a search box (some hold ~8,000 entries), selects the first match. */
    protected String select(String inputId, String text, String what) {
        return select(page.locator("p-select[inputid='" + inputId + "'], p-select:has(#" + inputId + ")").first(), text, new Locator.FilterOptions().setHasText(text), what);
    }

    protected String select(Locator dropdown, String text, Locator.FilterOptions wanted, String what) {
        try {
            dropdown.click(new Locator.ClickOptions().setTimeout(LARGE_LIST_MS));
            Locator options = page.locator("li[role=option]");
            options.first().waitFor(new Locator.WaitForOptions().setTimeout(LARGE_LIST_MS));
            Locator search = page.locator(".p-select-overlay input:visible");
            if (search.count() > 0) search.first().fill(text, new Locator.FillOptions().setTimeout(LARGE_LIST_MS));
            Locator match = options.filter(wanted).first();
            match.waitFor(new Locator.WaitForOptions().setTimeout(LARGE_LIST_MS));
            page.waitForTimeout(600);
            String chosen = match.textContent().trim();
            match.click(new Locator.ClickOptions().setTimeout(LARGE_LIST_MS));
            page.waitForTimeout(400);
            return chosen;
        } catch (Exception e) {
            System.out.println("MasterScreen.select " + what + ": " + e.getMessage());
            problems.add(what + " \"" + text + "\" could not be selected");
            return "";
        }
    }

    /** Types {@code text} into a box that suggests entries and selects the first suggestion. */
    protected String selectSuggestion(String id, String text, String what) {
        try {
            page.locator("#" + id).fill("", new Locator.FillOptions().setTimeout(8000));
            page.locator("#" + id).pressSequentially(text);
            Locator option = page.locator(".p-autocomplete-overlay li:visible").first();
            option.waitFor(new Locator.WaitForOptions().setTimeout(15000));
            String chosen = option.innerText().trim();
            if (chosen.toLowerCase().contains("no result")) { problems.add(what + " has no entry for \"" + text + "\""); return ""; }
            option.click();
            page.waitForTimeout(400);
            return chosen;
        } catch (Exception e) { problems.add(what + " \"" + text + "\" could not be selected"); return ""; }
    }

    /** Selects {@code label} in a plain (non-searchable) dropdown. */
    protected void choose(String id, String label, String what) {
        try { page.locator("#" + id).selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(label), new Locator.SelectOptionOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add(what + " \"" + label + "\" could not be selected"); }
    }

    /** A code of at most 10 characters (the screens' limit) and a remark that are new on every run. */
    protected void newCodeAndRemark(String prefix, String remark) {
        String stamp = String.format("%07d", (System.currentTimeMillis() / 100) % 10000000);
        lastCode = prefix + stamp;
        lastRemark = remark + " " + stamp;
    }

    public String submit(String buttonText) {
        problems.clear();
        lastToast = "";
        toastPng = null;
        try { button(buttonText).click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("the " + buttonText + " button could not be clicked"); return ""; }
        try {
            Locator toast = message();
            toast.waitFor(new Locator.WaitForOptions().setTimeout(20000));
            lastToast = toast.innerText().replaceAll("\\s+", " ").trim();
            toastPng = page.screenshot();
        } catch (Exception e) { problems.add("no message appeared after clicking " + buttonText); }
        return lastToast;
    }

    /** Where the screen shows the answer to a save. */
    protected Locator message() { return page.locator(".toast:visible").first(); }

    public boolean rejectedAsDuplicate() { return lastToast.toLowerCase().matches(".*(already|exist|duplicate).*"); }

    /** Some screens misspell the word ("added succesfully"), so one or two s are both accepted. */
    public boolean saveSucceeded() {
        String toast = lastToast.toLowerCase();
        return toast.matches("(?s).*\\bsucces+.*") && !rejectedAsDuplicate();
    }

    /** The table's code filter, or its general search box when it has no code filter. */
    protected Locator searchBox() { return page.locator("main input[aria-label='Filter Code'], main input[type=search]").last(); }

    /** Searches in the table's own filter box and returns the text of the rows left. */
    public List<String> searchInTable(String text) {
        waitUntilOnScreen();
        try {
            searchBox().fill(text, new Locator.FillOptions().setTimeout(10000));
        } catch (Exception e) { problems.add("the table's search box could not be used"); return new ArrayList<>(); }
        page.waitForTimeout(1500);
        return tableRows();
    }

    protected List<String> tableRows() {
        List<String> out = new ArrayList<>();
        Object rows = page.evaluate("() => [...document.querySelectorAll('main .ag-row, main tbody tr')].map(r =>"
                + " [...r.querySelectorAll('.ag-cell, td')].map(c => c.textContent.replace(/\\s+/g,' ').trim()).filter(Boolean).join(' | '))");
        for (Object r : (List<?>) rows) out.add(String.valueOf(r));
        return out;
    }

    /** The table row holding exactly the last saved code and remark, or "" when it is not there. */
    public String findSavedRow() {
        for (int i = 0; i < 6; i++) {
            for (String row : searchInTable(lastCode)) {
                List<String> cells = List.of(row.split(" \\| "));
                if (cells.contains(lastCode) && cells.contains(lastRemark)) return row;
            }
            page.waitForTimeout(1000);
        }
        return "";
    }

    /** Picks {@code date} in the calendar; the box itself cannot be typed in. */
    protected String pickDate(String id, java.time.LocalDate date, String what) { return pickDate(page.locator("#" + id), date, what); }

    protected String pickDate(Locator box, java.time.LocalDate date, String what) {
        String wanted = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").format(date);
        try {
            Locator calendar = page.locator("[role=dialog][aria-label='Choose Date']");
            // the calendar of the previous date can still be closing
            for (int i = 0; i < 20 && calendar.count() > 0; i++) page.waitForTimeout(150);
            box.click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(700);
            if (!calendar.isVisible())
                page.locator("p-datepicker").filter(new Locator.FilterOptions().setHas(box)).locator(".p-datepicker-input-icon-container > *").first().click(new Locator.ClickOptions().setTimeout(8000));
            calendar.waitFor(new Locator.WaitForOptions().setTimeout(8000));
            calendar.locator("button[aria-label='Choose Year']").click(new Locator.ClickOptions().setTimeout(5000));
            Locator years = calendar.locator(".p-datepicker-year");
            years.first().waitFor(new Locator.WaitForOptions().setTimeout(5000));
            for (int i = 0; i < 12; i++) {
                int first = Integer.parseInt(years.first().innerText().trim().substring(0, 4)); // a selected year is written twice
                if (date.getYear() >= first && date.getYear() < first + 10) break;
                calendar.locator("button[aria-label='" + (date.getYear() < first ? "Previous" : "Next") + " Decade']").click();
                page.waitForTimeout(250);
            }
            years.filter(new Locator.FilterOptions().setHasText(String.valueOf(date.getYear()))).click(new Locator.ClickOptions().setTimeout(5000));
            calendar.locator(".p-datepicker-month").nth(date.getMonthValue() - 1).click(new Locator.ClickOptions().setTimeout(5000));
            // the calendar numbers its months from 0
            calendar.locator("[data-date='" + date.getYear() + "-" + (date.getMonthValue() - 1) + "-" + date.getDayOfMonth() + "']").first().click(new Locator.ClickOptions().setTimeout(5000));
            page.waitForTimeout(400);
            String shown = box.inputValue();
            if (!wanted.equals(shown)) problems.add(what + " shows \"" + shown + "\" instead of \"" + wanted + "\"");
        } catch (Exception e) {
            System.out.println("MasterScreen.pickDate " + what + ": " + e.getMessage());
            problems.add(what + " " + wanted + " could not be selected in the calendar");
        }
        return wanted;
    }
}
