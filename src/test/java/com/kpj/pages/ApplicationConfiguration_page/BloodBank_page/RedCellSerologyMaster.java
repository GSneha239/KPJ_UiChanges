package com.kpj.pages.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Red Cell Serology Master</b> in the redesigned nHIS UI.
 *
 * <p>One record per blood group ("Blood Group already exist" otherwise), and only nine blood groups exist. The
 * table lists the blood group only; the Cell and Serum Grouping rows are shown on the Edit form.</p>
 */
public class RedCellSerologyMaster extends MasterScreen {

    public static final String CELL = "Cell Grouping", SERUM = "Serum Grouping";

    public String bloodGroup = "", result = "";
    private String serologyGroup = "";

    public RedCellSerologyMaster(Page page) { super(page, "Red Cell Serology Master", "/config/app-masters/blood-bank-red-cell-serology"); }

    private Locator section(String name) {
        return page.locator("main section.card").filter(new Locator.FilterOptions().setHasText(Pattern.compile(name + "\\s*\\("))).first();
    }

    private static Locator.FilterOptions exactly(String text) { return new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + text + "\\s*$")); }

    /** On the Add form: selects a blood group that is not in {@code tableRows}; false when all are used. */
    public boolean selectUnusedBloodGroup(List<String> tableRows) {
        Locator dropdown = page.locator("p-select[inputid='rc-bg']");
        List<String> offered;
        try {
            dropdown.click(new Locator.ClickOptions().setTimeout(8000));
            page.locator("li[role=option]").first().waitFor(new Locator.WaitForOptions().setTimeout(15000));
            offered = page.locator("li[role=option]").allTextContents();
            page.keyboard().press("Escape");
            page.waitForTimeout(500);
        } catch (Exception e) { problems.add("the Blood Group list could not be opened"); return false; }
        for (String o : offered) {
            String candidate = o.trim();
            if (tableRows.stream().noneMatch(row -> isFor(candidate, row))) {
                bloodGroup = select(dropdown, candidate, exactly(candidate), "Blood Group");
                result = "Negative";
                return ok();
            }
        }
        return false;
    }

    private static boolean isFor(String group, String row) { return row.equals(group) || row.startsWith(group + " | "); }

    /** Opens a saved record from the table. */
    public boolean openRecord(String group) {
        bloodGroup = group;
        try {
            for (String row : searchInTable(group)) {
                if (!isFor(group, row)) continue;
                page.locator("main .ag-row").filter(new Locator.FilterOptions().setHas(page.locator(".ag-cell").filter(exactly(group))))
                        .getByText("Edit").first().click(new Locator.ClickOptions().setTimeout(8000));
                section(SERUM).waitFor(new Locator.WaitForOptions().setTimeout(15000));
                page.waitForTimeout(1500);
                return true;
            }
            problems.add(group + " was not found in the table");
        } catch (Exception e) { problems.add(group + " could not be opened"); }
        return false;
    }

    /** On the Edit form: clears both groupings and switches to the result that was not stored before. */
    public void clearGroupings() {
        result = section(CELL).locator("tbody").innerText().contains("Positive") ? "Negative" : "Positive";
        for (String name : new String[]{CELL, SERUM}) {
            Locator delete = section(name).locator("button[title='Delete']");
            for (int i = 0; i < 20 && delete.count() > 0; i++) { delete.first().click(); page.waitForTimeout(400); }
        }
    }

    public String addGrouping(String name) {
        Locator card = section(name);
        serologyGroup = select(card.locator("p-select").nth(0), "", new Locator.FilterOptions(), "Red Cell Serology Group");
        select(card.locator("p-select").nth(1), result, exactly(result), "Result");
        try { card.locator("button").filter(exactly("Add")).click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Add could not be clicked in " + name); }
        page.waitForTimeout(700);
        if (!hasGrouping(name)) problems.add("the row was not added to " + name);
        return "Red Cell Serology Group = " + serologyGroup + ", Result = " + result;
    }

    public boolean hasGrouping(String name) {
        return section(name).locator("tbody tr").allInnerTexts().stream().anyMatch(r -> r.contains(serologyGroup) && r.contains(result));
    }

    public List<String> savedRows() { return tableRows(); }

    public boolean isListed() { return searchInTable(bloodGroup).stream().anyMatch(row -> isFor(bloodGroup, row)); }
}
