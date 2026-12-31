package com.kpj.pages.Investigation_page.Histopathology_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.List;

/** The filter form and the two grids used by Specimen Collection, Grossing and Sliding. Differences are in each page class. */
public abstract class HistoListScreen extends HistoScreen {

    public static final int ORDERS = 0, TESTS = 1;

    protected HistoListScreen(Page page) { super(page); }

    /** The button that records the work of this screen: Specimen, Gross or Slide. */
    public abstract String actionName();

    public List<String> filterFields() {
        return List.of("From Date", "From Time", "To Date", "To Time", "MRN", "Sub Group", "Test Name", "Sample No", "Order No", "Location");
    }

    public List<String> orderColumns() { return List.of("Order Date", "Order No", "Location", "MRN", "Patient Name"); }
    public List<String> testColumns() { return List.of("MRN", "Patient Name", "Order Date", "Order No", "Histo No"); }

    public void patientType(String name) {
        main().getByRole(AriaRole.RADIOGROUP, new Locator.GetByRoleOptions().setName("Patient Type"))
                .getByRole(AriaRole.RADIO, new Locator.GetByRoleOptions().setName(name).setExact(true)).check();
    }

    public boolean patientTypeIs(String name) {
        return main().getByRole(AriaRole.RADIOGROUP, new Locator.GetByRoleOptions().setName("Patient Type"))
                .getByRole(AriaRole.RADIO, new Locator.GetByRoleOptions().setName(name).setExact(true)).isChecked();
    }

    public List<String> subGroups() {
        List<String> out = new ArrayList<>();
        for (String s : field("Sub Group").locator("option").allInnerTexts()) if (!s.trim().equals("Select")) out.add(s.trim());
        return out;
    }

    public Locator grid(int which) { return main().getByRole(AriaRole.GRID).nth(which); }

    public List<String> headers(int which) {
        List<String> out = new ArrayList<>();
        for (String s : grid(which).getByRole(AriaRole.COLUMNHEADER).allInnerTexts()) if (!s.trim().isEmpty()) out.add(s.trim());
        return out;
    }

    private Locator dataRows(int which) { return grid(which).locator("[role='row']:has([role='gridcell'])"); }

    public int rows(int which) { return dataRows(which).count(); }

    /** Values of one column, found by its heading; empty when there are no rows or no such column. */
    public List<String> column(int which, String heading) {
        List<String> out = new ArrayList<>();
        Locator head = grid(which).getByRole(AriaRole.COLUMNHEADER).filter(new Locator.FilterOptions().setHasText(heading)).first();
        if (head.count() == 0) return out;
        String col = head.getAttribute("col-id");
        if (col == null) return out;
        for (String s : grid(which).locator("[role='gridcell'][col-id='" + col + "']").allInnerTexts()) out.add(s.trim());
        return out;
    }

    /** Puts the filters back to how the screen opens, so a check does not depend on the one before it. */
    public void resetFilters() {
        button("Clear").click();
        page.waitForTimeout(1500);
    }

    public void searchAndWait() {
        search();
        page.waitForTimeout(6000);
    }

    /** The number in one of the tiles Orders, Tests, Specimen Collected, Selected; -1 when it cannot be read. */
    public int tile(String label) {
        Object r = page.evaluate("(l) => { const e = [...document.querySelectorAll('main *')].find(x => x.children.length === 0 && x.textContent.trim() === l);"
                + " if (!e) return -1; let b = e.parentElement; for (let i = 0; i < 3 && b; i++, b = b.parentElement) {"
                + " const m = b.innerText.match(/\\d+/); if (m) return Number(m[0]); } return -1; }", label);
        return r instanceof Number ? ((Number) r).intValue() : -1;
    }

    public void findPatient(String mrn) {
        field("MRN").fill(mrn);
        button("Find Patient").click();
    }

    public boolean openPatientSearch() {
        button("Search Patient").click();
        try {
            page.getByRole(AriaRole.DIALOG).filter(new Locator.FilterOptions().setHasText("Patient Search")).first()
                    .waitFor(new Locator.WaitForOptions().setTimeout(10000));
            return true;
        } catch (Exception e) { return false; }
    }

    public boolean closeDialog() {
        page.keyboard().press("Escape");
        page.waitForTimeout(1000);
        return page.getByRole(AriaRole.DIALOG).filter(new Locator.FilterOptions().setHasText("Patient Search")).count() == 0;
    }

    public String openDialogText() {
        Locator d = page.getByRole(AriaRole.DIALOG);
        return d.count() > 0 && d.first().isVisible() ? d.first().innerText().replaceAll("\\s+", " ") : "";
    }

    /** Ticks every row of Test Details with the header box. Only for a list that holds the QA order alone. */
    public void selectAllTests() {
        grid(TESTS).getByRole(AriaRole.CHECKBOX, new Locator.GetByRoleOptions().setName("Column with Header Selection")).first().check();
        page.waitForTimeout(800);
    }

    public void pressAction() {
        button(actionName()).click();
        page.waitForTimeout(1000);
    }
}
