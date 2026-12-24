package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Pattern;

/** Application Configuration &gt; OT Configuration &gt; <b>OT Scheduling Master</b> in the redesigned nHIS UI. */
public class OtSchedulingMaster extends MasterScreen {

    public OtSchedulingMaster(Page page) { super(page, "OT Scheduling Master", "/ot/config/scheduling"); }

    private String table = "";

    /** The OT Table to schedule. */
    public void table(String name) { table = name; }

    @Override
    protected Locator searchBox() { return page.locator("main input[aria-label='Filter OT Table']").first(); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        lastCode = table;
        lastRemark = select("sc-th", "General OT", "OT Theatre");
        page.waitForTimeout(800);
        select("sc-tb", table, "OT Table");
        type("sc-st", "09:00", "Start Time");
        type("sc-et", "12:00", "End Time");
        for (String day : new String[]{"Monday", "Wednesday"}) {
            try { page.locator("main label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + day + "\\s*$"))).locator("input").check(new Locator.CheckOptions().setTimeout(8000)); }
            catch (Exception e) { problems.add(day + " could not be selected"); }
        }
        try {
            button("Add").click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(800);
        } catch (Exception e) { problems.add("the schedule could not be added"); }
        if (tableRows().stream().filter(r -> r.contains("09:00 AM")).count() < 2) problems.add("the schedule is not listed after clicking Add");
        return "OT Theatre = " + lastRemark + ", OT Table = " + table + ", 09:00 AM to 12:00 PM on Monday and Wednesday";
    }
}
