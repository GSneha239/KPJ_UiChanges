package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Forms</b> in the redesigned nHIS UI. */
public class Forms extends NursingScreen {

    public Forms(Page page) { super(page, "Forms", "/nursing/config/forms"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("", "");
        lastCode = form;
        lastRemark = type;
        choose("nc-id", form, "Form Name");
        choose("nc-formtypeid", type, "Form Type");
        return "Form Name = " + form + ", Form Type = " + type + " (its current type, so the hospital\'s setting stays the same)";
    }

    private String form = "", type = "";

    /** The screen only assigns a type to the hospital's own forms, so an active form that already has one is used. */
    @Override
    public boolean clickAdd() {
        for (int i = 0; i < 40 && form.isEmpty(); i++) {
            for (String row : tableRows()) {
                String[] cells = row.split(" \\| ");
                if (cells.length > 2 && cells[2].equals("Active")) { form = cells[0]; type = cells[1]; break; }
            }
            page.waitForTimeout(250);
        }
        if (!super.clickAdd()) return false;
        if (form.isEmpty()) problems.add("no active form with a Form Type is listed");
        return ok();
    }
}
