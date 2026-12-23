package com.kpj.pages.AncillaryServices_page.HouseKeeping_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.List;

/** Ancillary Services &gt; House Keeping &gt; House Keeping Schedule on L2: the Schedule Template and Assigning Schedule tabs. */
public class HouseKeepingSchedule extends HouseKeepingScreen {

    public HouseKeepingSchedule(Page page) { super(page); }

    @Override protected String routePath() { return "/ancillary/housekeeping-schedule"; }

    public boolean tab(String name) {
        try {
            Locator t = main().getByRole(AriaRole.TAB, new Locator.GetByRoleOptions().setName(name));
            t.click(click());
            settle();
            String field = name.startsWith("Schedule") ? "Name of Schedule Template" : "Assigned Date";
            return until(() -> main().locator("label:visible").filter(new Locator.FilterOptions().setHasText(field)).count() > 0, 8000);
        } catch (Exception e) { return false; }
    }

    /** Rows of the activities table of the open tab (the last visible table). */
    public List<List<String>> activityRows() { return cells(main().locator("table:visible").last()); }

    /** Clicks Add and waits for one more row. @return the rows afterwards */
    public List<List<String>> add() {
        int before = activityRows().size();
        clearMessages();
        press("Add");
        until(() -> activityRows().size() > before, 8000);
        return activityRows();
    }

    /** Saved template names (the list at the top of the Schedule Template tab). */
    public List<String> templateNames() {
        List<String> out = new ArrayList<>();
        for (String s : main().locator("table:visible").first().locator("tbody tr").allInnerTexts())
            if (!s.isBlank()) out.add(s.replaceAll("\\s+", " ").trim());
        return out;
    }

    public boolean waitTemplate(String name) { return until(() -> templateNames().stream().anyMatch(n -> n.contains(name)), 10000); }
}
