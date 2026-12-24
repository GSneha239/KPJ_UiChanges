package com.kpj.pages.Report_page.Report_Console;

import com.kpj.pages.ModuleScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;
import java.util.List;

/** Report &gt; Report Console: group, report, filters, Show Report (opens in a new tab). */
public class ReportViewerConsole extends ModuleScreen {

    /** The date filter has a different name on some reports; the first one offered is used. */
    private static final List<String> DATES = List.of("From Date_To Date", "Date Range", "Discharge From_Date to Discharge To_Date");

    public String shown = "";
    public byte[] png;

    public ReportViewerConsole(Page page) { super(page, "Report", "", "Report Console", "/reports/console"); }

    public boolean select(String group, String report) {
        problems.clear();
        if (!click(press(group).first(), group)) return false;
        page.waitForTimeout(1500);
        return click(press(report).first(), report) && awaitFilters();
    }

    private boolean awaitFilters() { page.waitForTimeout(1800); return true; }

    /** Enters the date filter when the report has one. */
    public String enterDates(LocalDate from, LocalDate to) {
        problems.clear();
        Locator filter = page.locator("main select[aria-label='Filter']");
        List<String> offered = filter.locator("option").allTextContents().stream().map(String::trim).toList();
        String dates = DATES.stream().filter(offered::contains).findFirst().orElse("");
        if (dates.isEmpty()) return "This report offers no date filter, only: " + String.join(", ", offered.subList(Math.min(1, offered.size()), offered.size()));
        try {
            filter.selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(dates));
            click(press("Add").last(), "Add");
            page.waitForTimeout(700);
            click(press("Add value").last(), "Add value");
            Locator boxes = page.locator("[role=dialog].dlg input");
            boxes.first().waitFor(new Locator.WaitForOptions().setTimeout(8000));
            String f = pickDate(boxes.nth(0), from, "From Date"), t = pickDate(boxes.nth(1), to, "To Date");
            page.locator("[role=dialog].dlg button").filter(new Locator.FilterOptions().setHasText("OK")).first().click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(500);
            return dates + ": From Date " + f + ", To Date " + t;
        } catch (Exception e) { problems.add("the date filter could not be entered"); return ""; }
    }

    /** Clicks Show Report and reads the report in its new tab; "" when it was shown, otherwise the reason. */
    public String showReport() {
        problems.clear();
        shown = "";
        png = null;
        Page tab;
        String[] message = {""};
        try {
            tab = page.waitForPopup(new Page.WaitForPopupOptions().setTimeout(20000), () -> {
                press("Show Report").last().click();
                // a refusal is shown for a few seconds only
                for (int i = 0; i < 12 && message[0].isEmpty() && page.context().pages().size() < 2; i++) {
                    if (page.locator(".toast:visible").count() > 0) { message[0] = page.locator(".toast:visible").first().innerText().replaceAll("\\s+", " ").trim(); png = page.screenshot(); }
                    else page.waitForTimeout(250);
                }
            });
        } catch (Exception e) { return "The report did not open." + (message[0].isEmpty() ? "" : " Message shown: \"" + message[0] + "\""); }
        String text = "";
        for (int i = 0; i < 90; i++) {
            tab.waitForTimeout(1000);
            try { text = String.valueOf(tab.evaluate("() => document.body.innerText.replace(/\\s+/g,' ').trim()")); } catch (Exception e) { continue; }
            if (i > 2 && !text.isEmpty() && !text.matches("(?is).*(loading|please wait|generating|preparing).*")) break;
        }
        tab.waitForTimeout(1500);
        // what follows the viewer's own toolbar is the report
        shown = text.replaceFirst("(?s)^.*?Print PDF Excel\\s*", "");
        png = tab.screenshot();
        tab.close();
        page.bringToFront();
        return "";
    }
}
