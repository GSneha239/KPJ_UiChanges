package com.kpj.pages.AncillaryServices_page.Dialysis_page;

import com.kpj.pages.AncillaryServices_page.AncillaryScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.regex.Pattern;

/** Ancillary Services &gt; Dialysis &gt; Dialysis Record List (/ancillary/dialysis-record; Add opens .../new). */
public class DialysisRecord extends AncillaryScreen {
    public DialysisRecord(Page page) { super(page); }

    @Override
    protected String routePath() { return "/ancillary/dialysis-record"; }

    @Override
    protected String menuGroup() { return "Dialysis"; }

    public boolean add() { return openForm("^\\s*Add Dialysis Record\\s*$", "/new"); }

    /** The Doctor field as shown (a drop-down or a box); "" when nothing is chosen. */
    public String doctor() {
        try {
            if (selectByLabel("Doctor").count() > 0) {
                String s = selected("Doctor");
                return s.matches("(?i)-*\\s*select\\s*-*") ? "" : s;
            }
            if (textbox("Doctor").count() > 0) return textbox("Doctor").inputValue();
            String s = chosen(main(), "Doctor");
            return s.matches("(?i).*select.*") || s.equals("null") ? "" : s;
        } catch (Exception e) { return ""; }
    }

    public String chooseDoctor() {
        try { return selectByLabel("Doctor").count() > 0 ? chooseAny("Doctor", null, 0) : pickAny("Doctor", 0); }
        catch (Exception e) { return ""; }
    }

    /** Fills the first three parameter boxes of the first {@code rows} time rows. @return the number of boxes that hold their value */
    public int timewise(int rows) {
        int held = 0;
        Locator boxes = main().getByRole(AriaRole.TEXTBOX, new Locator.GetByRoleOptions().setName(Pattern.compile("\\d\\d:00:00$")));
        try { boxes.first().waitFor(new Locator.WaitForOptions().setTimeout(10000)); } catch (Exception e) { return 0; }
        int perRow = 3, total = boxes.count();
        for (int i = 0; i < rows * perRow && i < total; i++) {
            String v = String.valueOf(10 + i);
            if (v.equals(fill(boxes.nth(i), v))) held++;
        }
        return held;
    }
}
