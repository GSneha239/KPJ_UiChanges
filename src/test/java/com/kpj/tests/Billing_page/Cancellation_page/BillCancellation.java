package com.kpj.tests.Billing_page.Cancellation_page;

import com.kpj.tests.BillingFlow;

import java.time.LocalDate;

/**
 * Billing &gt; Cancellation &gt; Bill: every search, tab and window, the checks of Save, and the cancellation of one bill.
 *
 * <p>A cancelled bill cannot be restored and Save asks no question, so a bill is only cancelled when its number is given: {@code -Dbc.cancel.bill=OPB...}
 * with {@code -Dbc.cancel.mrn} (default: the outpatient made for these tests). Without it the browser never sends the cancellation.</p>
 */
public class BillCancellation extends BillingFlow {

    public BillCancellation() { super("Billing_Bill cancellation"); }

    public static void main(String[] args) { BillCancellation t = new BillCancellation(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    /** A bill of a patient made for testing (Sarah Test); it is searched and looked at, never cancelled. */
    private static final String MRN = System.getProperty("bc.mrn", "PRN-01-1340454"), PATIENT = System.getProperty("bc.patient", "Sarah Test"), BILL = System.getProperty("bc.bill", "OPB000000682");
    private static final LocalDate BILL_DATE = LocalDate.parse(System.getProperty("bc.bill.date", "2026-12-24"));
    private static final String CANCEL_BILL = System.getProperty("bc.cancel.bill", "").trim(), CANCEL_MRN = System.getProperty("bc.cancel.mrn", OUTPATIENT).trim(), REASON = "System Testing";

    /** A bill of the outpatient made for these tests that was cancelled by this test on 28/12/2026. */
    private static final String CANCELLED = System.getProperty("bc.cancelled.bill", "OPB000000683"), CANCELLED_MRN = System.getProperty("bc.cancelled.mrn", OUTPATIENT);
    private static final int CANCELLED_YEAR = Integer.getInteger("bc.cancelled.year", 2026);

    private com.kpj.pages.Billing_page.Cancellation_page.BillCancellation bc;

    @Override
    protected void body() {
        meta("Billing - Bill cancellation", "Billing > Cancellation > Bill", "Search the bills of the test patient " + PATIENT + " in every way, open every tab and window, check the messages of Save, and cancel a bill made for the test.");
        bc = new com.kpj.pages.Billing_page.Cancellation_page.BillCancellation(page);
        if (!start(bc)) return;
        bc.neverCancel(true);

        action("before a patient", () -> {
            String said = bc.searchBills();
            result("Search without a patient", "Click Search before a patient is entered", "A message asks for the patient", said.toLowerCase().contains("patient first"), "Message shown: \"" + said + "\"", "No message asks for the patient.");
            said = bc.findPatient("OPD", "PRN-99-0000000");
            result("Find an unknown MRN", "Enter an MRN that does not exist and click Find patient", "A message says that the patient is not found", said.toLowerCase().contains("not found"), "Message shown: \"" + said + "\"", "No message says that the patient is not found.");
        });
        searchPatient();
        action("patient", () -> {
            String said = bc.findPatient("OPD", MRN), company = bc.find("Company (.+?) Bill no");
            result("Find the test patient", "Select OPD, enter MRN " + MRN + " and click Find patient", "The name and the company of the patient are shown", bc.ok() && bc.text().contains(PATIENT) && !company.isEmpty() && !company.equals("Select"), PATIENT + ", company " + company, "The patient or the company is not shown. " + said);
        });
        action("dates", () -> {
            LocalDate today = bc.now();
            String dates = bc.lastYear("bc-from", "bc-to");
            if (!result("Enter From Date and To Date", "Enter a date range of 1 year", "The dates are accepted", bc.ok(), dates, "The dates were not accepted.")) return;
            String said = bc.searchBills(), day = day(BILL_DATE);
            boolean inside = !BILL_DATE.isBefore(today.minusYears(1));
            if (inside) result("Search with a date range of 1 year", "Click Search with the 1 year date range", "The bill " + BILL + " of " + day + " is listed", listed(BILL), first(bc.rows()),
                    "No bill is listed, although bill " + BILL + " of " + day + " is inside this range. The search compares only the day and the month and ignores the year, so a range that goes over New Year hides bills. " + said);
            LocalDate from = LocalDate.of(BILL_DATE.getYear() - 1, 1, 1), to = LocalDate.of(BILL_DATE.getYear() - 1, 12, 31);
            dates = bc.dates(from, to);
            boolean set = bc.ok();
            bc.searchBills();
            result("Search in the year before the bill", "Enter " + day(from) + " to " + day(to) + " and click Search", "The bill of " + day + " is not listed", set && !listed(BILL), dates + ": no bill is listed", set ? "Bill " + BILL + " of " + day + " is listed, although it is not in this range. The search ignores the year." : "The dates were not accepted.");
        });
        boolean[] found = {false};
        action("bill", () -> {
            LocalDate end = LocalDate.of(BILL_DATE.getYear(), 12, 31), today = bc.now();
            String dates = bc.dates(BILL_DATE.withDayOfMonth(1), today.isBefore(end) ? today : end); // inside one year, where the search works
            boolean set = bc.ok();
            String said = bc.searchBills();
            found[0] = result("Search in the month of the bill", "Enter a date range in the same year as the bill and click Search", "The bill is listed", set && listed(BILL), dates + ". Listed: " + first(bc.rows()), "The bill " + BILL + " is not listed. " + said);
            if (!found[0]) return;
            double total = bc.amount("totalbillamount", BILL), concession = bc.amount("totalconcessionamount", BILL), tax = bc.amount("totaltaxamount", BILL), net = bc.amount("netbillamount", BILL), self = bc.amount("selfamount", BILL), payer = bc.amount("nonselfamount", BILL);
            result("Amounts of the bill", "Add up the amounts of the bill", "Total - concession + tax = net, and self pay + company pay = net", total > 0 && same(total - concession + tax, net) && same(self + payer, net),
                    "Total " + total + ", concession " + concession + ", tax " + tax + ", net " + net + ", self pay " + self + ", company pay " + payer, "The amounts do not add up: total " + total + ", concession " + concession + ", tax " + tax + ", net " + net + ", self pay " + self + ", company pay " + payer + ".");
            bc.enter("bc-no", BILL, "Bill no.");
            bc.searchBills();
            result("Search by Bill no.", "Enter Bill no. " + BILL + " and click Search", "Only this bill is listed", bc.ok() && bc.rows().size() == 1 && listed(BILL), first(bc.rows()), "The list shows " + bc.rows().size() + " bill(s).");
            bc.enter("bc-no", "OPB999999999", "Bill no.");
            said = bc.searchBills();
            result("Search an unknown Bill no.", "Enter Bill no. OPB999999999 and click Search", "No bill is listed", bc.ok() && bc.rows().isEmpty(), "No bill is listed" + (said.isEmpty() ? "" : ". Message shown: \"" + said + "\""), "The list shows " + first(bc.rows()) + ".");
            bc.enter("bc-no", "", "Bill no.");
            bc.tap("IPD");
            bc.searchBills();
            result("Search patient type IPD", "Select IPD and click Search", "The OPD bill is not listed", bc.ok() && !listed(BILL), "No OPD bill is listed", "The OPD bill " + BILL + " is listed under IPD.");
            bc.tap("OPD");
            bc.searchBills();
            result("Search patient type OPD", "Select OPD and click Search", "The OPD bill is listed", bc.ok() && listed(BILL), first(bc.rows()), "The OPD bill is not listed.");
        });
        tabs("List of cancelled bills", "List of bills");
        if (found[0]) windows();
        if (found[0]) saveChecks();
        cancelBill();
        cancelledBill();
        summary();
    }

    private void searchPatient() { look("Search patient", "The patient search window opens", "MRN"); }

    private void windows() {
        action("attachment", () -> {
            bc.openTabNamed("List of bills");
            bc.selectBill(BILL, false);
            String said = bc.attachmentMessage(BILL);
            result("Attachment without selecting the bill", "Click Attachment while the bill is not selected", "A message asks to select the bill", bc.windowText().isEmpty() && said.toLowerCase().contains("select"), "Message shown: \"" + said + "\"", "No message asks to select the bill.");
            bc.closeWindow();
            bc.fresh();
            if (!result("Select the bill", "Select the checkbox of the bill", "The bill is selected", bc.selectBill(BILL, true), "Bill " + BILL + " is selected", "The bill could not be selected.")) return;
            boolean open = bc.rowWindow("Attachment", BILL);
            if (!result("Attachment - open the window", "Click Attachment for the selected bill", "The document window opens", open, "The window opened: " + bc.windowTitle(), "The window did not open.")) return;
            var file = bc.document("Cancellation");
            bc.inWindow("#bc-file").setInputFiles(file);
            bc.pressInWindow("Add");
            if (!result("Attachment - add a document", "Choose a picture and click Add", "The document is in the list", bc.ok() && !bc.windowRow(file.name).isEmpty(), "Added " + file.name, "The document was not added to the list.")) return;
            bc.saveWindow("Save");
            if (!saved(bc, "Attachment - verify success toast message", "Click Save; read the message shown")) return;
            bc.closeWindow();
            bc.selectBill(BILL, true);
            bc.rowWindow("Attachment", BILL);
            String row = bc.windowRow(file.name);
            result("Attachment - verify entered data is stored", "Open Attachment again and look for the document", "The document is listed", !row.isEmpty(), "Stored: " + row, "The document is not listed, although it was saved.");
        });
        action("approved amount", () -> bc.selectBill(BILL, true));
        approvedAmount();
    }

    /** Save must refuse an incomplete cancellation. Should it not, the browser still stops the request. */
    private void saveChecks() {
        action("save checks", () -> {
            bc.selectBill(BILL, true);
            String said = bc.tapAndWait("Save", 4000);
            result("Save without a Cancellation reason", "Select the bill and click Save without a reason", "A message asks for the Cancellation reason", said.toLowerCase().contains("cancellation reason"), "Message shown: \"" + said + "\"", "No message asks for the reason.");
            bc.selectBill(BILL, false);
            String reason = bc.option("bc-rs", REASON, "Cancellation reason");
            bc.enter("bc-rm", "Automation " + bc.stamp, "Remark");
            result("Enter the remark and the reason", "Enter a remark and select the Cancellation reason", "The details are entered", bc.ok(), "Remark Automation " + bc.stamp + ", reason " + reason, "The details could not be entered.");
            said = bc.tapAndWait("Save", 4000);
            result("Save without selecting a bill", "Click Save while no bill is selected", "A message asks to select a bill", said.toLowerCase().contains("select bill"), "Message shown: \"" + said + "\"", "No message asks to select a bill.");
        });
    }

    private void cancelBill() {
        String how = "Select the bill, enter a remark and the reason, and click Save";
        if (CANCEL_BILL.isEmpty()) {
            action("cancel", () -> {
                bc.fresh();
                manual("Cancel a bill", how, "The success message appears and the bill moves to List of cancelled bills", "No bill was cancelled: a cancelled bill cannot be restored, so the test only cancels a bill that was made for it and is given by number. Please note that Save cancels the bill at once, without asking \"Are you sure?\".");
            });
            return;
        }
        action("cancel", () -> {
            reopen();
            LocalDate today = bc.now();
            bc.findPatient("OPD", CANCEL_MRN);
            bc.dates(LocalDate.of(today.getYear(), 1, 1), today);
            bc.enter("bc-no", CANCEL_BILL, "Bill no.");
            bc.searchBills();
            if (!result("Cancel a bill - find the bill", "Search bill " + CANCEL_BILL + " of the test patient " + CANCEL_MRN, "Only this bill is listed", bc.ok() && bc.rows().size() == 1 && listed(CANCEL_BILL) && listed(CANCEL_MRN), first(bc.rows()), "The list shows " + bc.rows().size() + " bill(s), so nothing was cancelled.")) return;
            boolean selected = bc.selectBill(CANCEL_BILL, true);
            String remark = "Automation " + bc.stamp, reason = bc.option("bc-rs", REASON, "Cancellation reason");
            bc.enter("bc-rm", remark, "Remark");
            if (!result("Cancel a bill - enter the details", "Select the bill, enter a remark and select the Cancellation reason", "All details are entered", selected && bc.ok(), "Bill " + CANCEL_BILL + ", Remark " + remark + ", reason " + reason, "Not all details could be entered.")) return;
            bc.neverCancel(false);
            bc.saveOnScreen("Save");
            bc.neverCancel(true);
            if (!saved(bc, "Verify success toast message", "Click Save; read the message shown")) return;
            page.waitForTimeout(1500);
            bc.searchBills();
            boolean gone = !listed(CANCEL_BILL);
            bc.openTabNamed("List of cancelled bills");
            result("Verify entered data is stored", "Search again and look in List of cancelled bills", "The bill is in List of cancelled bills and no longer in List of bills", gone && listed(CANCEL_BILL), "Stored: " + bc.wholeRow(CANCEL_BILL), gone ? "The bill is not in List of cancelled bills." : "The bill is still in List of bills.");
        });
    }

    /** The cancelled bill in its own list, and its print. */
    private void cancelledBill() {
        String bill = CANCEL_BILL.isEmpty() ? CANCELLED : CANCEL_BILL, mrn = CANCEL_BILL.isEmpty() ? CANCELLED_MRN : CANCEL_MRN;
        boolean[] shown = {false};
        action("cancelled", () -> {
            reopen();
            bc.findPatient("OPD", mrn);
            LocalDate end = LocalDate.of(CANCELLED_YEAR, 12, 31), today = bc.now();
            String dates = bc.dates(LocalDate.of(CANCELLED_YEAR, 1, 1), today.isBefore(end) ? today : end);
            boolean set = bc.ok();
            bc.searchBills();
            bc.openTabNamed("List of cancelled bills");
            shown[0] = result("Search a cancelled bill", "Search the patient " + mrn + " and click the tab List of cancelled bills", "The cancelled bill is listed", set && listed(bill), dates + ". Listed: " + first(bc.rows()), "The cancelled bill " + bill + " is not listed.");
        });
        if (shown[0]) report("Print the cancelled bill", "Click Print for the cancelled bill", "The print is shown with the number of the bill", bill, () -> bc.rowButton("Print cancellation", bill));
    }

    private boolean listed(String text) { return bc.rows().stream().anyMatch(r -> r.contains(text)); }

    private static boolean same(double a, double b) { return Math.abs(a - b) < 0.005; }

    private static String day(LocalDate d) { return d.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")); }
}
