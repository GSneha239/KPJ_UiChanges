package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.tests.BillingFlow;

/** Billing &gt; List Of Bills (menu entry "Bill List"): every filter, tab and row button. Nothing is sent outside this system. */
public class ListOfBillsTest extends BillingFlow {

    public ListOfBillsTest() { super("Billing_ListOfBills"); }

    public static void main(String[] args) { ListOfBillsTest t = new ListOfBillsTest(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    /** A bill of a patient made for testing (Sarah Test). */
    private static final String BILL = System.getProperty("bill.no", "OPB000000682");
    private static final String OUTSIDE = "It sends the bill outside this system, so it is not clicked by the test.";

    @Override
    protected void body() {
        meta("Billing - List Of Bills", "Billing > List Of Bills (Bill List)", "Search the bills of 1 year with every filter, then print, view, set the status and attach a document for the test bill " + BILL + ".");
        if (!start(new BillingPageScreen(page, "", "Bill List", "/billing/bill-list"))) return;
        String dates = screen.lastYear("bl-from", "bl-to");
        if (!result("Enter From Date and To Date", "Enter a date range of 1 year", "The dates are accepted", screen.ok(), dates, "The dates were not accepted.")) { summary(); return; }

        action("filters", () -> {
            screen.box("All", 0, true);
            int all = search("Patient type All", true), opd, ipd;
            screen.box("OPD", true); opd = search("Patient type OPD", true);
            screen.box("IPD", true); ipd = search("Patient type IPD", true);
            result("OPD and IPD add up", "Compare the three searches", "OPD and IPD together give All", all == opd + ipd, opd + " + " + ipd + " = " + all, opd + " OPD and " + ipd + " IPD bills do not give the " + all + " bills of All.");
            screen.box("All", 0, true);
            for (String type : new String[]{"Bill", "CN", "DN", "CN Refund"}) { screen.box(type, true); search("Type of Invoice " + type, false); }
            screen.box("All", 1, true);
            for (String e : new String[]{"Pending", "Completed"}) { screen.box(e, true); search("E-Invoice " + e, false); }
            screen.box("All", 2, true);
            screen.box("Cancelled Bills", true);
            search("Cancelled Bills", false);
            screen.box("Cancelled Bills", false);
        });
        report("Export to Excel", "Click Search, then Export to Excel", "An Excel file with the bills is downloaded", () -> { screen.box("All", 0, true); screen.tapAndWait("Search", 3000); return screen.button("Export to Excel"); });
        action("consolidated", () -> {
            screen.openTabNamed("Consolidated Bills");
            page.waitForTimeout(1500);
            result("Tab Consolidated Bills", "Click the tab Consolidated Bills", "The bills are listed", !screen.rows().isEmpty(), screen.rows().size() + " bill(s) shown. First: " + first(screen.rows()), "No bill is listed.");
            screen.openTabNamed("List of Bills");
        });

        action("bill", () -> {
            screen.enter("bl-no", BILL, "Bill No.");
            screen.tapAndWait("Search", 3000);
            result("Search by Bill No.", "Enter Bill No. " + BILL + " and click Search", "Only this bill is listed", screen.rows().size() == 1 && screen.rows().get(0).contains(BILL), first(screen.rows()), "The list shows " + screen.rows().size() + " bills.");
        });
        report("Print", "Click Print for the bill", "The bill is shown with its number", BILL, () -> screen.rowButton("Print bill " + BILL, BILL));
        report("Reprint", "Click Reprint for the bill", "The copy of the bill is shown with its number", BILL, () -> screen.rowButton("Reprint bill " + BILL, BILL));
        report("Print Discharge Slip", "Click Print in the Discharge Slip column", "The discharge slip is produced with the name of the patient", "Sarah", () -> screen.rowButton("Print Discharge Slip", BILL));
        rowLook("E-Bill submission history of " + BILL, "History", "E-Bill Submission Status");
        status("Status Invoice History");
        status("Credit Admin Status");
        action("attachment", () -> {
            boolean open = screen.rowWindow("Attachment", BILL);
            if (!result("Attachment - open the window", "Click Attachment for the bill", "The document window opens", open, "The window opened: " + screen.windowTitle(), "The window did not open.")) return;
            var file = screen.document("Automation");
            screen.inWindow("#bl-file").setInputFiles(file);
            screen.pressInWindow("Add");
            result("Attachment - add a document", "Select a picture and click Add", "The document is in the list", !screen.windowRow(file.name).isEmpty(), "Added " + file.name, "The document was not added to the list.");
            screen.saveWindow("Save");
            if (!saved(screen, "Attachment - verify success toast message", "Click Save; read the message shown")) return;
            screen.closeWindow();
            screen.rowWindow("Attachment", BILL);
            String row = screen.windowRow(file.name);
            result("Attachment - verify entered data is stored", "Open Attachment again and look for the document", "The document is listed", !row.isEmpty(), "Stored: " + row, "The document is not listed, although it was saved.");
        });
        action("approved amount", () -> {
            screen.inRow("input[type=checkbox]", BILL).setChecked(true, new com.microsoft.playwright.Locator.SetCheckedOptions().setForce(true));
            page.waitForTimeout(600);
            result("Select the bill", "Select the checkbox of the bill", "One bill is selected", screen.number("\\bSelected (\\d+)") == 1, "Selected 1", "The bill was not selected.");
        });
        approvedAmount();
        action("view", () -> {
            screen.problems.clear();
            screen.rowButton("View Bill", BILL).click();
            page.waitForTimeout(6000);
            result("View Bill", "Click View for the bill", "The bill opens", page.url().contains("/billing/opd-bill"), "The bill opened in " + screen.heading(), "The bill did not open.");
        });
        action("outside", () -> { reopen(); });
        for (String b : new String[]{"Submit e-Bill", "Generate E-Invoice", "Submit Text Output", "Submit FTP"}) notClicked(b, OUTSIDE);
        action("sms", () -> { screen.toastPng = null; manual("SMS", "Look for the SMS button of the bill; it is not clicked", "The button is in the row", "The button sends a message to the patient's phone, so it is not clicked by the test."); });
        summary();
    }

    private int search(String what, boolean needed) {
        boolean set = screen.ok();
        String said = screen.tapAndWait("Search", 3000);
        page.waitForTimeout(1200);
        int n = screen.number("\\bBills (\\d[\\d,]*) Net Bill Amount");
        String amount = screen.find("Net Bill Amount ([\\d.,-]+)");
        result("Search " + what, "Select " + what + " and click Search with the 1 year date range", "The bills are listed", set && n >= 0 && (n > 0 || !needed), n == 0 ? "No bill of this kind in the last 1 year. " + said : n + " bill(s), net amount " + amount, "The bills are not listed. " + said);
        return n;
    }

    private void rowLook(String title, String name, String mustShow) {
        action(name, () -> {
            boolean open = screen.rowWindow(title, BILL);
            result(name, "Click " + name + " for the bill", "The window opens", open && screen.windowText().contains(mustShow), "The window opened: " + BillingPageScreen.cut(screen.windowText(), 180), "The window did not open.");
        });
    }

    private void status(String title) {
        action(title, () -> {
            boolean open = screen.rowWindow(title, BILL);
            if (!result(title + " - open the window", "Click Status for the bill", "The window opens", open, "The window opened: " + screen.windowTitle(), "The window did not open.")) return;
            String remark = "Automation " + screen.stamp + " " + title.charAt(0), value = screen.option("bs-st", "", "Status");
            screen.enter("bs-rm", remark, "Remark");
            screen.pressInWindow("Add");
            if (!result(title + " - enter the details", "Select a status, enter a remark and click Add", "The status is in the table", screen.ok() && !screen.windowRow(remark).isEmpty(), value + ", Remark " + remark, "The status was not added to the table.")) return;
            screen.saveWindow("Save");
            if (!saved(screen, title + " - verify success toast message", "Click Save; read the message shown")) return;
            screen.closeWindow();
            screen.rowWindow(title, BILL);
            String row = screen.windowRow(remark);
            result(title + " - verify entered data is stored", "Open the window again and look for the remark", "The status is listed", !row.isEmpty(), "Stored: " + row, "The status is not listed, although it was saved.");
        });
    }
}
