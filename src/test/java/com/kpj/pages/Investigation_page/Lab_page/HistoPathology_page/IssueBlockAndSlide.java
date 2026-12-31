package com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Issue Block And Slide: hands over the blocks and slides of a histology test. */
public class IssueBlockAndSlide extends HistoScreen {

    public IssueBlockAndSlide(Page page) { super(page, "Issue Block And Slide", "/investigation/histo/issue-block-slide"); }

    /** 1 year, every collection status and all patient types. */
    public String enterFilter() {
        fresh();
        String dates = lastYear("ibFrom", "ibTo");
        box("All", 0, true); // Status
        box("All", 1, true); // Patient Type
        return dates + ", Status All, Patient Type All";
    }

    private Locator boxes() { return inWindow("tbody input[type=checkbox]"); }

    /** True when the blocks and slides in the open window were handed over before. */
    public boolean issuedBefore() { return !dialogButton("OK").isEnabled(); }

    public int selectedBoxes() {
        int n = 0;
        for (int i = 0; i < boxes().count(); i++) if (boxes().nth(i).isChecked()) n++;
        return n;
    }

    /** Selects every block and slide. The person who issues is filled in by the screen. */
    public String fillIssue() {
        fresh();
        int n = boxes().count();
        for (int i = 0; i < n; i++) boxes().nth(i).check(new Locator.CheckOptions().setTimeout(8000));
        if (n == 0) problems.add("the window lists no block and no slide. Grossing and Sliding must be done first");
        String by = shownIn("ibBy");
        if (by.isEmpty() || by.equalsIgnoreCase("Select")) problems.add("Issue By is empty and cannot be changed");
        return n + " block(s) and slide(s) selected, Issue By " + by;
    }

    private String shownIn(String id) { return String.valueOf(page.evaluate("id => { const s = document.getElementById(id); return s && s.selectedOptions[0] ? s.selectedOptions[0].text.trim() : ''; }", id)); }
}
