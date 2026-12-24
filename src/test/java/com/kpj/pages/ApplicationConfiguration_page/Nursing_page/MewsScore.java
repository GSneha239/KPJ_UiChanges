package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Mews Score</b> in the redesigned nHIS UI. */
public class MewsScore extends NursingScreen {

    public MewsScore(Page page) { super(page, "Mews Score", "/nursing/config/mews-score"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("MW", "Child Temperature Check");
        type("mw-code", lastCode, "Code");
        type("mw-desc", lastRemark, "Remark");
        choose("mw-app", "Pediatric", "Applicable For");
        if (!lineListed("Body Temperature")) {
            choose("mw-vital", "Body Temperature", "Vital");
            type("mw-score", "1", "Score");
            try { page.locator("main input[type=radio]").first().check(new Locator.CheckOptions().setTimeout(8000)); }
            catch (Exception e) { problems.add("Numeric could not be selected"); }
            type("mw-min", "36", "Min");
            type("mw-max", "38", "Max");
            addLine("Body Temperature", "the vital score");
        }
        type("mw-int", "Continue routine monitoring", "Interpretation");
        type("mw-fof", "0", "Future Observation From Score");
        type("mw-fot", "2", "Future Observation To Score");
        type("mw-iaf", "3", "Immediate Attention From Score");
        type("mw-iat", "5", "Immediate Attention To Score");
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Applicable For = Pediatric, Vital = Body Temperature (36 to 38, score 1), Interpretation and scores entered";
    }

    /** Another active record for the same patient group is not a duplicate code: new details would be refused again. */
    @Override
    public boolean rejectedAsDuplicate() { return !lastToast.contains("active MEWS") && super.rejectedAsDuplicate();
    }
}
