package com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Pattern;

/** Histo Result Entry and Histo Result Entry Admin Auth: the same screen; the second one asks for a reason. */
public class HistoResultEntry extends HistoScreen {

    public final boolean admin;

    public HistoResultEntry(Page page, boolean admin) {
        super(page, admin ? "Histo Result Entry Admin Auth" : "Result Entry Histo", admin ? "/investigation/histo/admin-auth" : "/investigation/histo/result-entry");
        this.admin = admin;
    }

    /** 1 year, all patient types, the histology sub group and the first level. */
    public String enterFilter(String status) {
        fresh();
        String dates = lastYear("hsFrom", "hsTo") + ", " + wholeDay("hsFromT", "hsToT");
        box("All", true);
        String group = pickIn("hsSub", SUB_GROUP, "Sub Group"), level = pickIn("hsLv", "", "Levels");
        pickIn("hsSt", status, "Status");
        return dates + ", Patient Type All, Sub Group " + group + ", Levels " + (level.isEmpty() ? "(the list is empty for this login)" : level) + ", Status " + status;
    }

    /** Clicks Edit on the first test of Test Details and waits for the result window. */
    public boolean openEntry() {
        fresh();
        // the Action column is in the fixed part of the table
        if (!click(page.locator("main ag-grid-angular").last().locator("button[title='Edit']").first(), "Edit")) return false;
        return windowOpens();
    }

    private boolean tab(String name) {
        try {
            inWindow("[role=tab]").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + name + "\\s*$"))).first().click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(500);
            return true;
        } catch (Exception e) { problems.add("the tab " + name + " could not be opened"); return false; }
    }

    /** Selects a template and clicks Add; writes the text itself when there is no template. */
    private String describeIn(int section, String what, String text) {
        Locator part = inWindow(".sgrp").nth(section);
        String template = pickIn(part.locator("select"), "", what + " template");
        if (!template.isEmpty()) { click(part.locator("button").filter(new Locator.FilterOptions().setHasText("Add")).first(), "Add"); page.waitForTimeout(1800); }
        Locator editor = part.locator("[contenteditable=true]");
        try {
            if (editor.innerText().trim().isEmpty()) { editor.click(); page.keyboard().type(text); page.waitForTimeout(300); }
            if (editor.innerText().trim().isEmpty()) problems.add("the " + what + " description is empty");
        } catch (Exception e) { problems.add("the " + what + " description could not be entered"); }
        return what + (template.isEmpty() ? " description" : " template " + template);
    }

    private void tickWithText(String label, String id, String text) {
        try {
            Locator tick = inWindow("label.chk").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + label + "\\s*$"))).locator("input");
            tick.check(new Locator.CheckOptions().setTimeout(8000));
            page.waitForTimeout(300);
            if (id.isEmpty()) inWindow("textarea[aria-label='" + label + "']").fill(text); else enter(id, text, label);
        } catch (Exception e) { problems.add(label + " could not be selected"); }
    }

    public String fillClinicalHistory() {
        fresh();
        if (!tab("Clinical History")) return "";
        enter("hsClin", "Test clinical history " + stamp, "Clinical History");
        enter("hsOpn", "Test operation notes " + stamp, "Operation Notes");
        tickWithText("Findings", "", "Test findings " + stamp);
        enter("hsDiag", "Test diagnosis " + stamp, "Diagnosis");
        enter("hsOther", "Test other information " + stamp, "Other Information");
        return "Clinical History, Operation Notes, Findings, Diagnosis and Other Information";
    }

    public String fillTemplate() {
        fresh();
        if (!tab("Template")) return "";
        enter("hsSpec", "Test specimen " + stamp, "Specimen Name");
        String done = "Specimen Name, " + describeIn(0, "Gross", "Test gross description " + stamp) + ", " + describeIn(1, "Microscopic", "Test microscopic description " + stamp);
        enter("hsDecal", "Test decal " + stamp, "Decal");
        enter("hsStain", "Test special stain " + stamp, "Special stain");
        String note = pickIn("hsNote", "", "Note");
        tickWithText("Addendum", "hsAdd", "Test addendum " + stamp);
        tickWithText("Ammendum", "hsAmm", "Test ammendum " + stamp);
        enter("hsFinal", finalImpression(), "Final Impression");
        if (admin) enter("hsReason", "Test reason " + stamp, "Reason for Admin Authentication");
        return done + ", Decal, Special stain" + (note.isEmpty() ? "" : ", Note " + note) + ", Addendum, Ammendum, Final Impression \"" + finalImpression() + "\"" + (admin ? ", Reason" : "");
    }

    public String finalImpression() { return "Test final impression " + stamp; }

    /** The Final Impression that the open window shows. */
    public String storedImpression() { return tab("Template") ? value("hsFinal") : ""; }

    /** What the tab Item Detail lists. */
    public String items() { return tab("Item Detail") ? cut(inWindow(".pane:not([hidden])").first().innerText().replaceAll("\\s+", " ").trim(), 200) : ""; }

    /** Selects the first specimen of the tab Specimen List; false when there is none. */
    public boolean selectSpecimen() {
        fresh();
        if (!tab("Specimen List")) return false;
        Locator tick = inWindow(".pane:not([hidden]) tbody input[type=checkbox]");
        if (tick.count() == 0) return false;
        tick.first().check(new Locator.CheckOptions().setTimeout(8000));
        return true;
    }

    /** Clicks Gross and waits for its window. */
    public boolean openGross() {
        fresh();
        if (!click(dialogButton("Gross"), "Gross")) return false;
        for (int i = 0; i < 40 && page.locator("#hsBlocks:visible").count() == 0; i++) page.waitForTimeout(250);
        page.waitForTimeout(600);
        return page.locator("#hsBlocks:visible").count() > 0;
    }

    /** Makes one block, or keeps the blocks made before, and enters a comment and a note. */
    public String fillGross() {
        fresh();
        boolean make = dialogButton("Make").isEnabled();
        if (make) { enter("hsBlocks", "1", "No of Casset/Block"); click(dialogButton("Make"), "Make"); page.waitForTimeout(600); }
        Locator comments = inWindow("tbody input[type=text]");
        if (comments.count() == 0) { problems.add("no block was made"); return ""; }
        comments.first().fill("Test block " + stamp);
        enter("hsGNote", "Test gross note " + stamp, "Note");
        return (make ? "1 block made" : comments.count() + " block(s) made before") + ", comment \"Test block " + stamp + "\" and a note";
    }

    /** True when the window lets a result be saved. */
    public boolean canSave() { return dialogButton("Save").isEnabled(); }
}
