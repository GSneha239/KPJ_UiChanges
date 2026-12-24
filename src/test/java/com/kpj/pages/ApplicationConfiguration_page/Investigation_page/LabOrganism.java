package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Lab Organism</b> in the redesigned nHIS UI. */
public class LabOrganism extends MasterScreen {

    public LabOrganism(Page page) { super(page, "Lab Organism", "/investigation/config/lab-organism"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("LO", "Escherichia Coli");
        type("lo-code", lastCode, "Code");
        type("lo-desc", lastRemark, "Description");
        String antibiotic = "";
        try {
            Locator box = page.locator("main tbody input[type=checkbox][aria-label^='Select ']").first();
            antibiotic = box.getAttribute("aria-label", new Locator.GetAttributeOptions().setTimeout(15000)).substring("Select ".length());
            box.check(new Locator.CheckOptions().setTimeout(8000));
            Locator row = page.locator("main tbody tr").first();
            String[][] breakPoints = {{"Sensitive", "20"}, {"Intermediate", "15"}, {"Resistant", "10"}};
            for (String[] point : breakPoints)
                row.locator("input[aria-label^='" + point[0] + ":']").fill(point[1], new Locator.FillOptions().setTimeout(8000));
        } catch (Exception e) { problems.add("an antibiotic and its break points could not be entered (the list needs at least one record in the Antibiotics master)"); }
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Antibiotic = " + antibiotic + " (Sensitive 20, Intermediate 15, Resistant 10)";
    }
}
