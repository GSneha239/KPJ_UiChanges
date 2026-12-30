package com.kpj.pages.Finance_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finance &gt; <b>Sap Integration</b> on the redesigned nHIS UI ({@code /billing/sap-integration}).
 *
 * <p>Healed on 30 Dec 2026 from the AngularJS version (kept beside this file as {@code .bak}). Seen live on nhistestl2:</p>
 * <ul>
 *   <li>Tabs Finance / Inventory log; filters Location, From date, To date (locked, follows From date). No Store filter.</li>
 *   <li>Search posts {@code /api/billing/finance/sap-integration/search}. Tabs Sap Integration Detail List / Error Log
 *       (grids Cr-Dr Mismatch and Blank GL Code).</li>
 *   <li>Save on an empty grid says "No records to save." and sends nothing.</li>
 * </ul>
 */
public class SapIntegration extends BasePage {

    private static final String ROUTE = "/billing/sap-integration";
    private static final String API = "/api/billing/finance/sap-integration/";
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final List<String> consoleErrors = new CopyOnWriteArrayList<>();
    private final List<String> writeCalls = new CopyOnWriteArrayList<>();

    public SapIntegration(Page page) {
        super(page);
        page.onConsoleMessage(m -> { if ("error".equals(m.type())) consoleErrors.add(m.text()); });
        // Nothing on this test may write: only the two searches (and plain reads) are let through.
        page.route("**" + API + "**", route -> {
            String method = route.request().method().toUpperCase();
            String url = route.request().url().replaceAll("\\?.*$", "");
            if ("GET".equals(method) || "OPTIONS".equals(method) || url.endsWith("/search") || url.endsWith("/inventory")) {
                route.resume();
            } else {
                writeCalls.add(method + " " + url);
                route.abort();
            }
        });
    }

    // ---- navigation -------------------------------------------------------

    /** Finance &gt; Sap Integration through the sidebar (a typed address signs the user out). */
    public boolean navigateViaMenu() {
        try {
            for (int i = 0; i < 3 && !menuOpen(); i++) {
                page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")).first().click();
                page.waitForTimeout(800);
            }
            Locator finance = page.locator("aside nav button[aria-expanded]").filter(new Locator.FilterOptions()
                    .setHasText(Pattern.compile("^\\s*Finance\\s*\\d*\\s*$"))).first();
            finance.waitFor(new Locator.WaitForOptions().setTimeout(20000));
            if (!"true".equals(finance.getAttribute("aria-expanded"))) finance.click();
            page.locator("aside nav a[href='" + ROUTE + "']").first().click();
            form().waitFor(new Locator.WaitForOptions().setTimeout(30000));
            page.waitForTimeout(2000);
        } catch (Exception e) {
            System.out.println("SapIntegration.nav: " + firstLine(e));
        }
        return onScreen();
    }

    private boolean menuOpen() {
        return Boolean.TRUE.equals(page.evaluate("() => { const a = document.querySelector('aside'); if (!a) return false;"
                + " const b = a.getBoundingClientRect(); return !a.classList.contains('mini') && b.width >= 200 && b.right > 8; }"));
    }

    public boolean onScreen() {
        return page.url().contains(ROUTE) && form().count() > 0;
    }

    private Locator main() { return page.locator("main").first(); }
    private Locator form() { return page.getByRole(AriaRole.FORM, new Page.GetByRoleOptions().setName("Sap integration filters")).first(); }
    private Locator dateBox(String label) { return form().getByLabel(label, new Locator.GetByLabelOptions().setExact(true)).first(); }

    private Locator button(String text) {
        return main().locator("button:visible").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^\\s*" + text + "\\s*$"))).first();
    }

    // ---- filters ----------------------------------------------------------

    /** {location, fromDate, toDate, toDateLocked, ""} as shown on the screen. */
    public String[] filters() {
        Locator to = dateBox("To date");
        boolean locked = !to.isEditable();
        return new String[]{location(), dateBox("From date").inputValue(), to.inputValue(), String.valueOf(locked), ""};
    }

    private String location() {
        return form().getByRole(AriaRole.COMBOBOX).first().innerText().trim();
    }

    /** Make sure a Location is chosen. Returns the Location shown. */
    public String ensureLocation() {
        String shown = location();
        if (shown.isEmpty() || shown.equalsIgnoreCase("-Select-")) {
            form().getByRole(AriaRole.COMBOBOX).first().click();
            page.getByRole(AriaRole.OPTION).first().click();
            page.waitForTimeout(500);
        }
        return location();
    }

    /** Pick From date (dd/MM/yyyy) in the calendar, as a user does. Returns {from, to}. */
    public String[] setFromDate(String ddMMyyyy) {
        LocalDate target = LocalDate.parse(ddMMyyyy, DMY);
        Locator box = dateBox("From date");
        String current = box.inputValue();
        YearMonth shown = current.isEmpty() ? YearMonth.now() : YearMonth.from(LocalDate.parse(current, DMY));
        box.click();
        Locator calendar = page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Choose Date"));
        calendar.waitFor(new Locator.WaitForOptions().setTimeout(8000));
        long months = ChronoUnit.MONTHS.between(shown, YearMonth.from(target));
        String arrow = months < 0 ? "Previous Month" : "Next Month";
        for (long i = 0; i < Math.abs(months); i++) {
            calendar.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(arrow)).click();
            page.waitForTimeout(200);
        }
        Locator cells = calendar.locator("[role='grid'] td");
        List<String> days = new ArrayList<>();
        for (String s : cells.allInnerTexts()) days.add(s.trim());
        int first = days.indexOf("1");   // the cells before it belong to the previous month
        cells.nth(first + target.getDayOfMonth() - 1).locator("span").first().click();
        page.waitForTimeout(800);
        return new String[]{box.inputValue(), dateBox("To date").inputValue()};
    }

    /** True when the screen has a Store filter (the old UI had one; none was seen on this UI). */
    public boolean hasStoreFilter() {
        return form().getByText("Store", new Locator.GetByTextOptions().setExact(true)).count() > 0;
    }

    // ---- search / grids ---------------------------------------------------

    /** Click Search and wait for its answer. Returns the request body sent, or null when no good answer came. */
    public String search() {
        try {
            com.microsoft.playwright.Response resp = page.waitForResponse(r -> r.url().contains(API + "search"),
                    new Page.WaitForResponseOptions().setTimeout(60000),
                    () -> form().locator("button[type='submit']").click());
            page.waitForTimeout(2000);
            return resp.status() < 400 ? String.valueOf(resp.request().postData()) : null;
        } catch (Exception e) {
            System.out.println("SapIntegration.search: " + firstLine(e));
            return null;
        }
    }

    private String mainText() { return main().innerText().replaceAll("\\s+", " "); }

    /** The "n record(s)" figure of a list: "detail", "mismatch" or "blankgl". -1 when the list is not on view. */
    public int gridRows(String which) {
        String title = "mismatch".equals(which) ? "Cr-Dr Mismatch" : "blankgl".equals(which) ? "Blank GL Code" : "Sap Integration Detail List";
        Matcher m = Pattern.compile(Pattern.quote(title) + "\\s*([\\d,]+) record\\(s\\)").matcher(mainText());
        return m.find() ? Integer.parseInt(m.group(1).replace(",", "")) : -1;
    }

    public int totalRecords() { return gridRows("detail"); }

    /** The totals shown above the list, e.g. "4 line(s) Total Cr 53.00 Total Dr 53.00 Cr-Dr balanced". */
    public String totals() {
        Matcher m = Pattern.compile("[\\d,]+ line\\(s\\).*?(Cr-Dr \\w+)").matcher(mainText());
        return m.find() ? m.group() : "";
    }

    public String firstDetailRow() {
        Locator row = main().locator(".ag-center-cols-container [role='row']").first();
        return row.count() == 0 ? "" : row.innerText().replaceAll("\\s*\\n\\s*", " | ");
    }

    /** Column headings of the Detail List. The grid draws only those in view, so it is scrolled across. */
    @SuppressWarnings("unchecked")
    public List<String> detailColumns() {
        Object r = page.evaluate("async () => { const grid = document.querySelector('main .ag-root'); if (!grid) return [];"
                + " const view = grid.querySelector('.ag-center-cols-viewport'); const seen = new Set();"
                + " const read = () => grid.querySelectorAll('.ag-header-cell-text').forEach(h => { const t = h.textContent.trim(); if (t) seen.add(t); });"
                + " for (let x = 0, i = 0; i < 60; i++, x += 300) { view.scrollLeft = x; await new Promise(f => setTimeout(f, 120)); read();"
                + "   if (x > view.scrollWidth) break; } view.scrollLeft = 0; return [...seen]; }");
        return r instanceof List ? (List<String>) r : new ArrayList<>();
    }

    public void openTab(String label) {
        main().getByRole(AriaRole.TAB, new Locator.GetByRoleOptions()
                .setName(Pattern.compile("^" + Pattern.quote(label)))).first().click();
        page.waitForTimeout(1200);
    }

    public boolean headingShown(String text) { return mainText().contains(text); }

    // ---- save / clear -----------------------------------------------------

    /** Click Save. Returns the message(s) shown, plus anything that went wrong. Call only with an empty grid. */
    public String clickSave() { return clickFooter("Save"); }

    public String clickClear() { return clickFooter("Clear"); }

    private String clickFooter(String name) {
        int before = consoleErrors.size();
        int writes = writeCalls.size();
        button(name).click();
        page.waitForTimeout(1500);
        List<String> out = new ArrayList<>();
        Locator said = page.getByText("No records to save.", new Page.GetByTextOptions().setExact(true));
        if (said.count() > 0 && said.first().isVisible()) out.add("message: No records to save.");
        else for (String t : page.locator(".p-toast-message:visible, [role='alert']:visible").allInnerTexts())
            if (!t.trim().isEmpty()) out.add("message: " + t.trim().replaceAll("\\s+", " "));
        for (String e : consoleErrors.subList(before, consoleErrors.size())) out.add("console error: " + e.split("\n")[0]);
        for (String w : writeCalls.subList(writes, writeCalls.size())) out.add("save request stopped by the test: " + w);
        return String.join(" | ", out);
    }

    private static String firstLine(Exception e) { return String.valueOf(e.getMessage()).split("\n")[0]; }
}
