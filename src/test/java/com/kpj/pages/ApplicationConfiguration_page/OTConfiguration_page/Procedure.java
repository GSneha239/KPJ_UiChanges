package com.kpj.pages.ApplicationConfiguration_page.OTConfiguration_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Pattern;

/** Application Configuration &gt; OT Configuration &gt; <b>Procedure</b> in the redesigned nHIS UI. */
public class Procedure extends MasterScreen {

    public Procedure(Page page) { super(page, "Procedure", "/ot/procedure"); }

    private static final String SERVICE_MASTER = "/inventory/config/service-master";

    /** A procedure is a service: it is added through the Service Item Master button of this screen. */
    @Override
    public boolean clickAdd() {
        problems.clear();
        try {
            button("Service Item Master").click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForURL(Pattern.compile(SERVICE_MASTER + "$"), new Page.WaitForURLOptions().setTimeout(20000));
            page.waitForTimeout(1500);
            button("Add").click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForURL(Pattern.compile(SERVICE_MASTER + "/new$"), new Page.WaitForURLOptions().setTimeout(20000));
            page.locator("main input[aria-label^='Pricing policy ']").first().waitFor(new Locator.WaitForOptions().setTimeout(20000));
        } catch (Exception e) { problems.add("the New Service form did not open"); }
        return ok();
    }

    @Override
    protected Locator searchBox() { return page.locator("main input[aria-label='Filter Code']").first(); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PR", "Skin Biopsy");
        type("se-code", lastCode, "Service Code");
        type("se-name", lastRemark, "Service Name");
        String group = select("se-grp", "Doctor Procedure", "Group");
        page.waitForTimeout(800);
        String subGroup = select("se-sgrp", "Doctor Procedure", "Sub Group");
        String policy = "";
        try {
            Locator box = page.locator("main input[aria-label^='Pricing policy ']").first();
            policy = box.getAttribute("aria-label").replace("Pricing policy ", "");
            box.check(new Locator.CheckOptions().setTimeout(8000));
        } catch (Exception e) { problems.add("a Pricing Policy could not be selected"); }
        return "Service Code = " + lastCode + ", Service Name = " + lastRemark + ", Group = " + group + ", Sub Group = " + subGroup + ", Pricing Policy = " + policy;
    }
}
