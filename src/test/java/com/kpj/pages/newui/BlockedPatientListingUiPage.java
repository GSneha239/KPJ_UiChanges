package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.List;

/** Billing &gt; Blocked Patient Listing on the new UI (/billing/blocked-patients). Read only: Block, Unblock and Blocked Payment are never clicked. */
public class BlockedPatientListingUiPage {

    public static final String DETAIL = "Blocked patient listing detail", HISTORY = "Block/Unblock history";

    private final Page page;

    public BlockedPatientListingUiPage(Page page) {
        this.page = page;
        page.setViewportSize(2800, 1500);        // the grids only draw the columns in view
        page.waitForTimeout(1500);
    }

    /** The "You do not have permission ..." notice, or "". */
    public String noPermission() {
        Locator n = page.locator("main").getByText("do not have permission");
        return n.count() == 0 ? "" : n.first().innerText().trim();
    }

    public boolean enabled(String button) { return page.locator("main button:text-is('" + button + "')").last().isEnabled(); }

    public String date(String id, String ddMMyyyy) {
        Locator f = page.locator("#" + id);
        f.click();
        f.press("Control+a");
        f.pressSequentially(ddMMyyyy);
        f.press("Tab");
        page.keyboard().press("Escape");
        page.waitForTimeout(500);
        return f.inputValue();
    }

    /** Clicks Search; returns the message shown, "" if none. */
    public String search() {
        page.locator("main button[type=submit]:text-is('Search')").click();
        page.waitForTimeout(5000);
        return String.join(" | ", page.locator("div.toast:visible").allInnerTexts()).replaceAll("\\s+", " ").trim();
    }

    public void tab(String name) {
        page.locator("main button:text-is('" + name + "')").click();
        page.waitForTimeout(4000);
    }

    /** The "N record(s)" of the open tab. */
    public int records() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("([\\d,]+) record\\(s\\)").matcher(page.locator("main").innerText());
        return m.find() ? Integer.parseInt(m.group(1).replace(",", "")) : -1;
    }

    public List<String> headers() {
        return page.locator("main .ag-header-cell-text:visible").allInnerTexts().stream().map(String::trim).filter(h -> !h.isEmpty()).toList();
    }

    /** One column, the rows drawn. */
    public List<String> column(String id) { return page.locator("main .ag-row .ag-cell[col-id='" + id + "']:visible").allInnerTexts().stream().map(String::trim).toList(); }
}
