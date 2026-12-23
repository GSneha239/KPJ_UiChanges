package com.kpj.pages.AncillaryServices_page.HouseKeeping_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/** Ancillary Services &gt; House Keeping &gt; Employee Tracking on L2. */
public class EmployeeTracking extends HouseKeepingScreen {

    public EmployeeTracking(Page page) { super(page); }

    @Override protected String routePath() { return "/ancillary/employee-tracking"; }

    public List<String> employees() { return dropdownOptions("Employee Name"); }

    public boolean selectEmployee(String name) { return pick("Employee Name", name).isEmpty(); }

    public List<List<String>> assignedRows() { return cells(main().locator("table:visible").first()); }

    /** Assigned rows that have a status list which can be changed. */
    public Locator editableRows() { return main().locator("table:visible tbody tr:has(select:enabled)"); }

    private Locator statusBox() { return editableRows().first().locator("select").first(); }

    private Locator remarkBox() { return editableRows().first().locator("textarea, input[type=text], input:not([type])").last(); }

    public String selectStatus(List<String> preferred) {
        Locator s = statusBox();
        List<String> offered = new ArrayList<>();
        for (String o : s.locator("option").allTextContents()) offered.add(o.trim());
        for (String p : preferred) if (offered.contains(p)) return chooseOption(s, p);
        return offered.size() > 1 ? chooseOption(s, offered.get(1)) : "";
    }

    public boolean enterRemark(String text) {
        try { remarkBox().fill(text); return text.equals(remarkBox().inputValue()); }
        catch (Exception e) { problem = "Remark: " + e.getMessage(); return false; }
    }

    /** The status and remark the first editable row holds now, as {status, remark}. */
    public String[] firstRow() {
        try { return new String[]{statusBox().locator("option:checked").innerText().trim(), remarkBox().inputValue()}; }
        catch (Exception e) { return new String[]{"", ""}; }
    }
}
