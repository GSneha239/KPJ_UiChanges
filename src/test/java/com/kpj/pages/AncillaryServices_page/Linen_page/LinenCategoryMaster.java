package com.kpj.pages.AncillaryServices_page.Linen_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ancillary Services &gt; Linen &gt; <b>Linen Category Master</b> in the redesigned application: the shared master form (Form Name, Code*,
 * Remark*, MIMS fields, Submit, Clear) above a plain table (Action, Code, Remark, Status). Inspected on L2 23/12/2026; Submit was not clicked.
 */
public class LinenCategoryMaster extends LinenScreen {

    public static final String ROUTE = "/ancillary/masters/linen-category";

    public LinenCategoryMaster(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }

    public String formName() {
        Locator combo = main().locator("form [role=combobox]").first();
        String t = combo.innerText().trim();
        return t.isEmpty() ? String.valueOf(combo.getAttribute("aria-label")) : t;
    }

    public String maxLength(String label) { return String.valueOf(box(label).getAttribute("maxlength")); }

    public boolean submitEnabled() { return button(main(), "Submit").first().isEnabled(); }

    /** Clicks Submit (when enabled) and returns what the screen said. */
    public String submit() {
        clearMessages();
        if (!submitEnabled()) return "Submit is disabled; " + feedback(500);
        button(main(), "Submit").first().click(click());
        return feedback(6000);
    }

    public List<String> columns() {
        List<String> out = new ArrayList<>();
        Locator t = main().locator("table").first();
        for (String s : t.locator("thead tr").first().locator("th,td,[role=columnheader]").allInnerTexts()) if (!s.isBlank()) out.add(s.replaceAll("\\s+", " ").trim());
        return out;
    }

    private Locator filter(String column) {
        return main().getByRole(AriaRole.TEXTBOX, new Locator.GetByRoleOptions().setName("Filter " + column).setExact(true));
    }

    public boolean hasFilter(String column) { return filter(column).count() > 0; }

    /** Types into the Code column filter. @return the data rows then shown */
    public int filterByCode(String text) {
        filter("Code").first().fill(text);
        page.waitForTimeout(1200);
        return rows();
    }

    public int rows() { return tableRows(0).size(); }

    public String rowText(String code) {
        Locator r = main().locator("table tbody tr").filter(new Locator.FilterOptions().setHasText(code));
        return r.count() == 0 ? "" : r.first().innerText().replaceAll("\\s+", " ").trim();
    }

    /** The "N of M" count beside the list title; -1 when not shown. */
    public int listCount() {
        Matcher m = Pattern.compile("list\\s+(\\d+)\\s+of\\s+(\\d+)", Pattern.CASE_INSENSITIVE).matcher(text().replaceAll("\\s+", " "));
        return m.find() ? Integer.parseInt(m.group(2)) : -1;
    }

    public boolean hasSearch() { return main().getByRole(AriaRole.SEARCHBOX).count() > 0; }

    public boolean hasPager() { return main().locator(".p-paginator, .ag-paging-panel, [class*=pagination]").count() > 0; }
}
