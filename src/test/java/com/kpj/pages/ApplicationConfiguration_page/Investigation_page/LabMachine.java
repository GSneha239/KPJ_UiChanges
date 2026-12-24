package com.kpj.pages.ApplicationConfiguration_page.Investigation_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Investigation &gt; <b>Lab Machine</b> (menu label "Lab Machine Master") in the redesigned nHIS UI. */
public class LabMachine extends MasterScreen {

    public LabMachine(Page page) { super(page, "Lab Machine Master", "/investigation/config/lab-machine"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("LM", "Chemistry Analyser");
        type("lm-code", lastCode, "Code");
        type("lm-name", lastRemark, "Machine Name");
        type("lm-print", "Chemistry Analyser", "Print Name");
        type("lm-pc", "GLU", "Machine Para. Code");
        type("lm-pn", "Glucose", "Machine Para. Name");
        String parameter = select("lm-tp", "Blood Glucose", "Parameter Name");
        try {
            button("Add").click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(600);
        } catch (Exception e) { problems.add("the parameter could not be added"); }
        if (ok() && tableRows().stream().noneMatch(r -> r.startsWith("GLU | Glucose"))) problems.add("the parameter is not listed after clicking Add");
        return "Code = " + lastCode + ", Machine Name = " + lastRemark + ", Machine Para. Code = GLU, Machine Para. Name = Glucose, Parameter Name = " + parameter;
    }
}
