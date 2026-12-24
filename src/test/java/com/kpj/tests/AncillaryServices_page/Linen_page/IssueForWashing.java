package com.kpj.tests.AncillaryServices_page.Linen_page;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Issue For Washing: NEW checks: the project had no script or test case. Stores: -Dissue.from= (Housekeeping), -Dissue.to= (CSSD). */
public class IssueForWashing extends LinenTestBase {

    public IssueForWashing() { super("AncillaryServices_Linen_IssueForWashing"); }

    public static void main(String[] args) { new IssueForWashing().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Issue For Washing", "Ancillary Services > Linen > Issue For Washing", "New checks (no existing test cases): the screen opens, New, one item issued with quantity 1, Save.");
        com.kpj.pages.AncillaryServices_page.Linen_page.IssueForWashing s = new com.kpj.pages.AncillaryServices_page.Linen_page.IssueForWashing(page);
        if (!open(s, "Issue For Washing")) return;
        check("List controls", "Look at the list screen", "From Store, To Store, Search and New are shown",
                s.shown("From Store") && s.shown("To Store") && s.hasButton("Search") && s.text().contains("New"), "Labels " + s.labels());
        boolean opened = false;
        try { page.getByRole(com.microsoft.playwright.options.AriaRole.BUTTON, new com.microsoft.playwright.Page.GetByRoleOptions().setName("New")).first().click(); opened = true; page.waitForTimeout(4000); } catch (Exception ignore) { }
        check("Open the New form", "Click New", "The entry form shows From Store, To Store, Item Code, Item Name, Quantity, Remarks, Save and Back",
                opened && s.shown("From Store") && s.shown("To Store") && s.shown("Quantity") && s.shown("Remarks") && s.hasButton("Save") && s.hasButton("Back"),
                "Labels " + s.labels());
        noWrites("Nothing sent before Save", "Watch the API calls up to this point");

        String from = System.getProperty("issue.from", "Housekeeping"), to = System.getProperty("issue.to", "CSSD");
        String done = "The issue is saved and a confirmation is shown";
        String heldFrom = s.choose("From Store", from), heldTo = s.choose("To Store", to);
        if (!check("Select the stores", "Select From Store '" + from + "' and To Store '" + to + "'", "Both are selected", from.equals(heldFrom) && to.equals(heldTo),
                "From '" + heldFrom + "', To '" + heldTo + "'")) return;
        boolean picked = s.pickItem("Item Name", "a", 120000);
        if (!check("Add an item", "Type 'a' into Item Name, pick the first item, quantity 1, press Enter", "The item is added to the list", picked && addOne(s),
                picked ? "Rows: " + s.tableRows(0).size() : "No item was offered for the From Store")) return;
        s.type("Remarks", "AUTOTEST Linen issue for washing");
        if (!write) not("NOT RUN", "Click Save", "Click Save", done, "Save moves stock");
        else {
            String m = s.save();
            check("Click Save", "Click Save", done, com.kpj.pages.AncillaryServices_page.Linen_page.LinenScreen.saved(m), m.isEmpty() ? "No message shown" : m);
        }
    }

    private boolean addOne(com.kpj.pages.AncillaryServices_page.Linen_page.IssueForWashing s) {
        s.type("Quantity", "1");
        s.box("Quantity").press("Enter");
        page.waitForTimeout(1200);
        return !s.tableRows(0).isEmpty();
    }
}
