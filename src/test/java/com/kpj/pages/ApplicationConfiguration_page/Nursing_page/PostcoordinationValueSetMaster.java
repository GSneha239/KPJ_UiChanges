package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Postcoordination Value Set Master</b> (menu label "Postcoordination Value Sets Master") in the redesigned nHIS UI. */
public class PostcoordinationValueSetMaster extends NursingScreen {

    public PostcoordinationValueSetMaster(Page page) { super(page, "Postcoordination Value Sets Master", "/nursing/config/postcoordination-value-set"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("", "");
        java.util.concurrent.ThreadLocalRandom random = java.util.concurrent.ThreadLocalRandom.current();
        lastCode = "";
        lastRemark = "XS0T (Mild)";
        try {
            // another ICD-11 code on every run, because a code can have only one value set for each axis
            page.locator("#pc-code").fill("", new Locator.FillOptions().setTimeout(8000));
            page.locator("#pc-code").pressSequentially("1" + "ABCDEFG".charAt(random.nextInt(7)));
            Locator codes = page.locator("main li[role=option]:has(b)");
            codes.first().waitFor(new Locator.WaitForOptions().setTimeout(20000));
            page.waitForTimeout(1500);
            Locator code = codes.nth(random.nextInt(codes.count()));
            lastCode = code.locator("b").innerText().trim();
            code.click(new Locator.ClickOptions().setTimeout(8000));
        } catch (Exception e) { problems.add("ICD-11 Code could not be selected"); return ""; }
        choose("pc-axis", "Severity", "Axis Type");
        try { page.locator("main label").filter(new Locator.FilterOptions().setHasText("XS0T - Mild")).locator("input").check(new Locator.CheckOptions().setTimeout(15000)); }
        catch (Exception e) { problems.add("the Extension Code XS0T - Mild could not be selected"); }
        return "ICD-11 Code = " + lastCode + " (" + page.locator("#pc-desc").inputValue() + "), Axis Type = Severity, Extension Code = XS0T - Mild";
    }
}
