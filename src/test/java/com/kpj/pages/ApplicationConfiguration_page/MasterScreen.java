package com.kpj.pages.ApplicationConfiguration_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Shared behaviour of the simple master screens in the redesigned nHIS UI: open from the sidebar search,
 * fill, submit, read the toast, and search the saved record in the table's own filter box.
 *
 * <p>Two designs exist: {@code /masters/common/*} has the form on the list page and a "Filter Code" box;
 * {@code /config/app-masters/*} has an Add button, a {@code /new} form and a "Search the list" box.</p>
 */
public class MasterScreen extends BasePage {

    private static final String MENU_SEARCH = "input[aria-label='Search menu'], input[placeholder='Search menu']";

    /** Lists of ~8,000 options freeze the page for several seconds while they are drawn. */
    private static final int LARGE_LIST_MS = 45000;

    private final String menuQuery;
    private final String path;

    public final List<String> problems = new ArrayList<>();
    public String lastCode = "", lastRemark = "", lastToast = "";
    public byte[] toastPng;

    public MasterScreen(Page page, String menuQuery, String path) {
        super(page);
        this.menuQuery = menuQuery;
        this.path = path;
    }

    public boolean ok() { return problems.isEmpty(); }

    public boolean navigateViaMenu() {
        problems.clear();
        try {
            Locator search = page.locator(MENU_SEARCH).first();
            if (!search.isVisible()) page.locator("button[aria-label='Toggle menu']").first().click(new Locator.ClickOptions().setTimeout(5000));
            search.fill(menuQuery, new Locator.FillOptions().setTimeout(8000));
            page.locator("nav a[href='" + path + "']").first().click(new Locator.ClickOptions().setTimeout(8000));
        } catch (Exception e) { problems.add("\"" + menuQuery + "\" could not be opened from the menu"); }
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
        try {
            Locator box = page.locator("#" + id);
            box.fill(value, new Locator.FillOptions().setTimeout(8000));
            if (!value.equals(box.inputValue())) problems.add(what + " shows \"" + box.inputValue() + "\" instead of \"" + value + "\"");
        } catch (Exception e) { problems.add(what + " could not be entered"); }
    }

    /** Opens the list, searches it for {@code text} when it has a search box (some hold ~8,000 entries), selects the first match. */
    protected String select(String inputId, String text, String what) {
        return select(page.locator("p-select[inputid='" + inputId + "']"), text, new Locator.FilterOptions().setHasText(text), what);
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
            Locator toast = page.locator(".toast:visible").first();
            toast.waitFor(new Locator.WaitForOptions().setTimeout(20000));
            lastToast = toast.innerText().replaceAll("\\s+", " ").trim();
            toastPng = page.screenshot();
        } catch (Exception e) { problems.add("no message appeared after clicking " + buttonText); }
        return lastToast;
    }

    public boolean rejectedAsDuplicate() { return lastToast.toLowerCase().matches(".*(already|exist|duplicate).*"); }

    public boolean saveSucceeded() { return lastToast.toLowerCase().contains("success") && !rejectedAsDuplicate(); }

    /** Searches in the table's own filter box and returns the text of the rows left. */
    public List<String> searchInTable(String text) {
        waitUntilOnScreen();
        try {
            page.locator("main input[aria-label='Filter Code'], main input[aria-label='Search the list']").last()
                    .fill(text, new Locator.FillOptions().setTimeout(10000));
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
}
