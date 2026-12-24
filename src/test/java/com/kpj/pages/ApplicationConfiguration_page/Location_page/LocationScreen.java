package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/**
 * Shared behaviour of the Application Configuration &gt; Location screens in the redesigned nHIS UI: calendars, weekly
 * slots, dropdowns whose entries can be used only once, and tables searched by a column of their own.
 */
public class LocationScreen extends MasterScreen {

    protected static final String LOCATION = "KPJ DAMANSARA SPECIALIST HOSPITAL";
    protected static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final String filterLabel;

    /** Column filters and the cells expected in the saved row, for records without a code of their own. */
    protected final Map<String, String> filters = new LinkedHashMap<>();
    protected final List<String> expectedCells = new ArrayList<>();

    /** Entries that already have a record, read from the table before the form is opened. */
    protected final Set<String> used = new TreeSet<>();

    public LocationScreen(Page page, String menuQuery, String path, String filterLabel) {
        super(page, menuQuery, path);
        this.filterLabel = filterLabel;
    }

    @Override
    protected Locator searchBox() { return filterBox(filterLabel); }

    protected Locator filterBox(String label) { return page.locator("main input[aria-label='" + label + "']").first(); }

    @Override
    public String findSavedRow() {
        if (expectedCells.isEmpty()) return super.findSavedRow();
        try {
            for (Map.Entry<String, String> f : filters.entrySet()) {
                filterBox(f.getKey()).fill(f.getValue(), new Locator.FillOptions().setTimeout(15000));
                page.waitForTimeout(1500);
            }
        } catch (Exception e) { problems.add("the table's search boxes could not be used"); return ""; }
        for (int i = 0; i < 10; i++) {
            for (String row : wideTableRows()) if (List.of(row.split(" \\| ")).containsAll(expectedCells)) return row;
            page.waitForTimeout(1000);
        }
        return "";
    }

    /** The rows with every column: a wide table only draws the columns in view, so it is read at both ends. */
    private List<String> wideTableRows() {
        Object rows = page.evaluate("async () => { const m = new Map(); const view = document.querySelector('main .ag-center-cols-viewport');"
                + " const read = () => document.querySelectorAll('main .ag-row').forEach(r => { const k = r.getAttribute('row-index'); if (!m.has(k)) m.set(k, new Map());"
                + "   r.querySelectorAll('.ag-cell').forEach(c => { const t = c.textContent.replace(/\\s+/g, ' ').trim(); if (t) m.get(k).set(c.getAttribute('col-id'), t); }); });"
                + " read(); if (view) { view.scrollLeft = 100000; await new Promise(r => setTimeout(r, 500)); read(); view.scrollLeft = 0; await new Promise(r => setTimeout(r, 300)); }"
                + " return [...m.values()].map(c => [...c.values()].join(' | ')); }");
        List<String> out = new ArrayList<>();
        for (Object r : (List<?>) rows) out.add(String.valueOf(r));
        return out.isEmpty() ? tableRows() : out;
    }

    /** Every entry of a dropdown. */
    protected List<String> options(String inputId, String what) {
        List<String> out = new ArrayList<>();
        try {
            page.locator("p-select[inputid='" + inputId + "'], p-select:has(#" + inputId + ")").first().click(new Locator.ClickOptions().setTimeout(15000));
            page.locator("li[role=option]").first().waitFor(new Locator.WaitForOptions().setTimeout(15000));
            page.waitForTimeout(500);
            for (String s : page.locator("li[role=option]").allTextContents()) {
                String text = s.replaceAll("\\s+", " ").trim();
                if (!text.isEmpty() && !text.equalsIgnoreCase("No results found")) out.add(text);
            }
            page.keyboard().press("Escape");
            page.waitForTimeout(400);
        } catch (Exception e) { problems.add("the " + what + " list could not be opened"); }
        return out;
    }

    /** Selects the entry whose whole text is {@code text} ("A" must not select "Allen"). */
    protected String selectExactly(String inputId, String text, String what) {
        String whole = "^\\s*" + text.replaceAll("[.*+?^${}()|\\[\\]\\\\/]", "\\\\$0").replace(" ", "\\s+") + "\\s*$";
        String chosen = select(page.locator("p-select[inputid='" + inputId + "'], p-select:has(#" + inputId + ")").first(), text,
                new Locator.FilterOptions().setHasText(Pattern.compile(whole)), what);
        page.waitForTimeout(700);
        return chosen.replaceAll("\\s+", " ");
    }

    /** Selects a random entry that is not in {@link #used}. */
    protected String selectUnused(String inputId, String what) {
        List<String> free = options(inputId, what);
        free.removeAll(used);
        if (free.isEmpty()) { if (ok()) problems.add("every " + what + " in the list already has a record, so there is nothing new to add"); return ""; }
        return selectExactly(inputId, random(free), what);
    }

    protected static <T> T random(List<T> list) { return list.get(ThreadLocalRandom.current().nextInt(list.size())); }

    protected static LocalDate randomDayAhead(int maxDays) { return LocalDate.now().plusDays(ThreadLocalRandom.current().nextInt(2, maxDays)); }

    /** Picks {@code date} in the calendar; the box itself cannot be typed in. */
    protected String pickDate(String id, LocalDate date, String what) {
        String wanted = DMY.format(date);
        try {
            Locator calendar = page.locator("[role=dialog][aria-label='Choose Date']");
            page.locator("#" + id).click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(800);
            if (!calendar.isVisible())
                page.locator("p-datepicker:has(#" + id + ") .p-datepicker-input-icon-container > *").first().click(new Locator.ClickOptions().setTimeout(8000));
            calendar.waitFor(new Locator.WaitForOptions().setTimeout(8000));
            // the calendar numbers its months from 0
            Locator day = calendar.locator("[data-date='" + date.getYear() + "-" + (date.getMonthValue() - 1) + "-" + date.getDayOfMonth() + "']:not(.p-disabled)");
            String month = date.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + date.getYear();
            for (int i = 0; i < 14 && !month.equals(shownMonth(calendar)); i++) {
                String before = shownMonth(calendar);
                calendar.locator("button[aria-label='Next Month']").click();
                for (int w = 0; w < 30 && before.equals(shownMonth(calendar)); w++) page.waitForTimeout(100);
            }
            day.first().click(new Locator.ClickOptions().setTimeout(5000));
            page.waitForTimeout(400);
            String shown = page.locator("#" + id).inputValue();
            if (!wanted.equals(shown)) problems.add(what + " shows \"" + shown + "\" instead of \"" + wanted + "\"");
        } catch (Exception e) {
            System.out.println("LocationScreen.pickDate " + what + ": " + e.getMessage());
            problems.add(what + " " + wanted + " could not be selected in the calendar");
        }
        return wanted;
    }

    private static String shownMonth(Locator calendar) {
        return calendar.locator("button[aria-label='Choose Month']").innerText().trim() + " " + calendar.locator("button[aria-label='Choose Year']").innerText().trim();
    }

    /** Selects the days, enters 09:00 to 17:00 and clicks Add; skipped when the slots are still listed from an earlier try. */
    protected String addSlots(String startId, String endId, String... days) {
        String entered = "09:00 AM to 05:00 PM on " + String.join(", ", days);
        if (tableRows().stream().anyMatch(r -> r.contains("09:00 AM"))) return entered;
        type(startId, "09:00", "Start Time");
        type(endId, "17:00", "End Time");
        selectDays(days);
        clickAddLine("the time slot");
        if (ok() && tableRows().stream().filter(r -> r.contains("09:00 AM")).count() < days.length) problems.add("the time slots are not listed after clicking Add");
        return entered;
    }

    protected void selectDays(String... days) {
        for (String day : days) {
            try {
                page.locator("main label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + day + "\\s*$"))).locator("input")
                        .check(new Locator.CheckOptions().setTimeout(8000));
            } catch (Exception e) { problems.add(day + " could not be selected"); }
        }
    }

    protected void clickAddLine(String what) {
        try {
            button("Add").click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(800);
        } catch (Exception e) { problems.add(what + " could not be added"); }
    }

    /** Reads column {@code column} (first is 0) of every page of the table into {@link #used}. */
    protected void readUsed(int column) {
        try {
            page.locator("main select[aria-label='Items per page'], main select[aria-label='Rows per page']").first()
                    .selectOption(new SelectOption().setLabel("100"), new Locator.SelectOptionOptions().setTimeout(10000));
            page.waitForTimeout(1200);
            Locator next = page.locator("main button[aria-label='Next page']").first();
            for (int i = 0; i < 20; i++) {
                for (String row : tableRows()) {
                    String[] cells = row.split(" \\| ");
                    if (cells.length > column) used.add(cells[column]);
                }
                if (next.count() == 0 || next.isDisabled()) break;
                next.click();
                page.waitForTimeout(700);
            }
        } catch (Exception e) { System.out.println("LocationScreen.readUsed: " + e.getMessage()); }
    }
}
