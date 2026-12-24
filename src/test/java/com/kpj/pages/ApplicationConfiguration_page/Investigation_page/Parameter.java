package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Parameter</b> (menu label "Parameter Master") in the redesigned nHIS UI. */
public class Parameter extends MasterScreen {

    public Parameter(Page page) { super(page, "Parameter Master", "/investigation/config/parameter"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PM", "Serum Sodium");
        type("pm-code", lastCode, "Parameter Code");
        type("pm-name", lastRemark, "Parameter Name");
        type("pm-print", "Serum Sodium", "Print Name");
        String unit = select("pm-unit", "/hpf", "Parameter Unit");
        type("pm-loinc", "2951-2", "LOINC Code");
        type("pm-conv", "1", "Conversion Factor");
        String[][] range = {{"ar-lo", "135", "Lower Value"}, {"ar-up", "145", "Upper Value"}, {"ar-al", "130", "Alert Low"},
                {"ar-ah", "150", "Alert High"}, {"ar-cl", "120", "Critical Low"}, {"ar-ch", "160", "Critical High"}};
        for (String[] r : range) type(r[0], r[1], r[2]);
        try {
            button("Add").click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(800);
        } catch (Exception e) { problems.add("the Age Wise Range could not be added"); }
        if (ok() && tableRows().stream().noneMatch(r -> r.contains("135 | 145"))) problems.add("the Age Wise Range is not listed after clicking Add");
        return "Parameter Code = " + lastCode + ", Parameter Name = " + lastRemark + ", Print Name = Serum Sodium, Parameter Unit = " + unit
                + ", LOINC Code = 2951-2, Conversion Factor = 1, Age Wise Range for all genders = 135 to 145 (alert 130 / 150, critical 120 / 160)";
    }

    @Override
    protected Locator searchBox() {
        return page.locator("main input[aria-label='Filter Parameter Code']");
    }
}
