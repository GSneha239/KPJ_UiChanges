package com.kpj.tests.Billing_page;

import com.google.gson.JsonObject;
import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.tests.BillingFlow;

import java.util.List;

import static com.kpj.pages.Billing_page.BillingPageScreen.of;

/**
 * Billing &gt; Debit Note List of the redesigned nHIS UI: searches, filters, pages, the approval buttons, Print, and the form behind Add.
 * When the form lets it, the test SAVES debit notes of one service on the bill of its own test patient ({@code -Ddn.mrn=}) and verifies, approves
 * and rejects those. Debit notes of others are only looked at.
 */
public class DebitNoteList extends BillingFlow {

    private static final String PATIENT = System.getProperty("dn.mrn", "PRN-01-1340454"), PATIENT_NAME = "Sarah Test";

    private com.kpj.pages.Billing_page.DebitNoteList dn;
    private List<JsonObject> opd = List.of();

    public DebitNoteList() { super("Billing_Debit note list"); }

    public static void main(String[] args) {
        DebitNoteList t = new DebitNoteList();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Billing - Debit note list", "Billing > Debit Note List", "Search the debit notes in every way, check the approval buttons and Print, and raise a debit note for a test patient.");
        dn = new com.kpj.pages.Billing_page.DebitNoteList(page);
        if (!start(dn)) return;
        dn.guardSaves("debit-notes", "list|setup");
        dn.guardSaves("op-ip-debit-note", "bills|charges|setup");
        action("today", () -> {
            int n = dn.notes("Search").size();
            result("Search of today", "Click Search with the dates shown (today)", "The debit notes of today are listed, or a message says that there are none", dn.ok() && (n > 0 || dn.lastToast.toLowerCase().contains("no record")), n + " debit note(s). Message shown: \"" + dn.lastToast + "\"", "The list is empty and no message is shown.");
        });
        for (String type : List.of("IPD", "OPD")) action("search", () -> {
            String dates = dn.lastYear("dn-from", "dn-to");
            dn.tap(type);
            List<JsonObject> list = dn.notes("Search");
            if (type.equals("OPD")) opd = list;
            result("Search " + type, "Enter a date range of 1 year, select " + type + " and click Search", "The debit notes of " + type + " bills are listed", dn.ok() && !list.isEmpty() && list.stream().allMatch(o -> of(o, "opd_ipd").equals(type.equals("OPD") ? "0" : "1")), dates + ". " + list.size() + " on page 1. First: " + first(dn.rows()), list.isEmpty() ? "No debit note is listed." : "Debit notes of the other patient type are listed too.");
        });
        if (!opd.isEmpty()) {
            action("pages", this::pages);
            action("bill", this::billFilter);
            action("patient", this::patient);
            action("approval", this::approvalButtons);
            report("Print", "Click Print on the first debit note", "The debit note opens with the name of the patient", of(opd.get(0), "patientfullinfo"), () -> dn.rowButton("Print debit note", of(opd.get(0), "tranno")));
        }
        action("add", this::form);
        summary();
    }

    private List<JsonObject> year() {
        page.locator("#dn-mrn").fill("");
        page.locator("#dn-bill").fill("");
        dn.lastYear("dn-from", "dn-to");
        dn.tap("OPD");
        return dn.notes("Search");
    }

    private void pages() {
        List<JsonObject> next = dn.notes("Next");
        result("Next page", "Click Next", "Page 2 shows other debit notes", dn.number("Page (\\d+)") == 2 && next.stream().noneMatch(o -> opd.stream().anyMatch(p -> of(p, "id").equals(of(o, "id")))), "Page 2: " + next.size() + " debit note(s). First: " + first(dn.rows()), "The same debit notes are shown again.");
        List<JsonObject> back = dn.notes("Prev");
        result("Previous page", "Click Prev", "Page 1 is shown again", dn.number("Page (\\d+)") == 1 && !back.isEmpty() && of(back.get(0), "id").equals(of(opd.get(0), "id")), "Page 1 is shown again", "Page 1 is not shown.");
    }

    private void billFilter() {
        String no = of(opd.get(opd.size() - 1), "tranno");
        year();
        page.locator("#dn-bill").fill(no);
        List<JsonObject> one = dn.notes("Search");
        result("Search by Bill no.", "Enter " + no + " in Bill no. and click Search", "Only this debit note is listed", one.size() == 1 && of(one.get(0), "tranno").equals(no), no + " is listed", one.size() + " debit notes are listed: the bill number is not used in the search.");
        page.locator("#dn-bill").fill("XX999999999");
        List<JsonObject> none = dn.notes("Search");
        result("Search by an unknown Bill no.", "Enter XX999999999 in Bill no. and click Search", "Nothing is listed", none.isEmpty(), "Message shown: \"" + dn.lastToast + "\"", none.size() + " debit notes are listed: the bill number is not used in the search.");
    }

    private void patient() {
        year();
        String mrn = of(opd.get(0), "mrno");
        patientSteps("dn-mrn", mrn);
        List<JsonObject> mine = dn.notes("Search");
        result("Search by MRN", "Click Search", "Only the debit notes of this patient are listed", !mine.isEmpty() && mine.stream().allMatch(o -> of(o, "mrno").equals(mrn)), mine.size() + " debit note(s) of " + mrn, "Debit notes of other patients are listed, or none.");
    }

    /** Only selects an answer: Confirm is not clicked on the debit notes of others. */
    private void approvalButtons() {
        List<JsonObject> list = year();
        JsonObject done = list.stream().filter(o -> !of(o, "verifiedby").isEmpty()).findFirst().orElse(null), waiting = list.stream().filter(o -> of(o, "verifiedby").isEmpty()).findFirst().orElse(null);
        if (done != null) {
            String no = of(done, "tranno");
            result("Verified debit note", "Look at Verify / reject of " + no, "A decision that was made can't be changed", !dn.open(no, "Verify") && !dn.confirm(no, "Verify").isEnabled(), "Verify, Reject and Confirm are disabled", "The decision can still be changed.");
        }
        if (waiting == null) { manual("Debit note that is not verified", "Select Verify", "Confirm can be clicked", "Not tested: every debit note on page 1 is verified."); return; }
        String no = of(waiting, "tranno");
        boolean before = dn.confirm(no, "Verify").isEnabled(), after = dn.choose(no, "Verify");
        result("Debit note that is not verified", "Select Verify on " + no + "; Confirm is not clicked", "Confirm can only be clicked after Verify or Reject is selected", !before && after, "Confirm is disabled before and enabled after the selection", "Confirm is " + (before ? "enabled before" : "still disabled after") + " the selection.");
        year();
    }

    // ---- raising a debit note ---------------------------------------------------------------------

    private void form() {
        dn.tap("Add");
        page.waitForURL("**/op-ip-debit-note", new com.microsoft.playwright.Page.WaitForURLOptions().setTimeout(15000));
        page.waitForTimeout(1500);
        result("Add", "Click Add", "The form OP/IP debit note opens", dn.heading().equals("OP/IP debit note"), "The form is open", "The heading is \"" + dn.heading() + "\".");
        refused("Save", "Add - Save without a patient", "Click Save on the empty form", "A message asks for the MRN", "The empty debit note is sent to be saved.");
        page.locator("#dn-mrn").fill("9999999999");
        String said = dn.tapAndWait("Find patient", 5000);
        result("Add - Find patient with an unknown MRN", "Enter 9999999999 and click Find patient", "A message says that the patient is not found", !said.isEmpty(), "Message shown: \"" + said + "\"", "Nothing happens and no message is shown.");
        if (!fill("Add - ")) return;
        String no = save("Add - ");
        if (no == null) return;
        decide(no, "Verify", "verified");
        decide(no, "Approve", "approved");
        dn.tap("Add");
        page.waitForTimeout(2500);
        String second = fill("Second debit note - ") ? save("Second debit note - ") : null;
        if (second != null) decide(second, "Reject", "rejected");
    }

    private boolean fill(String step) {
        page.locator("#dn-mrn").fill(PATIENT);
        List<JsonObject> bills = dn.bills();
        page.waitForTimeout(1500);
        if (!result(step + "Find patient", "Enter MRN " + PATIENT + " and click Find patient", "The bills of the patient are listed", !bills.isEmpty(), bills.size() + " bill(s). First: " + first(dn.rows()), "No bill is listed.")) return false;
        dn.lastYear("dn-from", "dn-to");
        page.locator("main .ag-row[row-index='0'] [col-id=tranno]").first().click();
        page.waitForTimeout(1800);
        int charged = dn.lines();
        result(step + "Select a bill", "Click the bill " + of(bills.get(0), "tranno"), "The services of the bill are listed", charged > 0, charged + " service(s) listed", "No service is listed.");
        boolean added = dn.addService();
        result(step + "Add without a service", "Click Add with nothing entered", "A message asks for a service", !added && !dn.lastToast.isEmpty(), "Message shown: \"" + dn.lastToast + "\"", "No message is shown.");
        dn.fresh();
        String service = dn.service("Registration", "1");
        added = dn.ok() && dn.addService();
        String quantity = dn.lastLine("quantity");
        result(step + "Add a service", "Enter the service " + service + " and quantity 1 and click Add", "The service is listed with quantity 1", added && quantity.matches("1(\\.0+)?"), "Listed: " + dn.lastLine("servicename") + ", quantity " + quantity + ", amount " + dn.lastLine("totalamount"), added ? "The quantity of the new line shows \"" + quantity + "\" instead of 1." : "The service is not added.");
        if (!added) return false;
        dn.fresh();
        dn.selectLine(COST_CENTER);
        String paymode = dn.option("dn-pm", "Late Charges", "Debit note code paymode");
        page.locator("#dn-rem").fill("Automation " + dn.stamp);
        return result(step + "Enter the details", "Select the new service and its cost centre, the paymode and enter a remark", "All details are entered and the debit amount is shown", dn.ok() && !dn.find("Debit amount ([\\d.,]+)").matches("|0\\.00"), COST_CENTER + ", " + paymode + ", debit amount " + dn.find("Debit amount ([\\d.,]+)"), "Not all details could be entered.");
    }

    /** Saves the debit note and finds it in the list; its number, or null. */
    private String save(String step) {
        dn.tap("Save");
        for (int i = 0; i < 24 && dn.windowText().isEmpty(); i++) page.waitForTimeout(250);
        String asked = dn.windowText();
        if (!result(step + "Save", "Click Save", "The question to validate the cost centres is shown, so that the debit note can be saved", asked.contains("Validated"), "Question shown: \"" + BillingPageScreen.cut(asked, 150) + "\"", "Nothing happens: no question and no message is shown, and the debit note is not saved.")) {
            manual("Save, verify, approve, decline and reject a debit note", "Save a debit note, then use Verify / reject and Approve / decline with Confirm", "A success message appears each time and the decision is stored", "Not tested: the app does not save a debit note, so this test has none of its own. The debit notes of others are not changed.");
            return null;
        }
        dn.fresh();
        dn.letSave = true;
        try { dn.closeWindowWith("Validated"); page.waitForTimeout(3000); } finally { dn.letSave = false; }
        String shown = dn.windowText().isEmpty() ? dn.lastToast : dn.windowText();
        result(step + "Save - verify success message", "Click Validated and read the message shown", "A success message appears", shown.toLowerCase().contains("success"), "Message shown: \"" + BillingPageScreen.cut(shown, 150) + "\"", "Message shown: \"" + BillingPageScreen.cut(shown, 150) + "\".");
        dn.closeWindow();
        dn.navigateViaMenu();
        JsonObject mine = year().stream().filter(o -> of(o, "mrno").equals(PATIENT) && of(o, "remark").equals("Automation " + dn.stamp) && of(o, "verifiedby").isEmpty()).findFirst().orElse(null);
        result(step + "Save - verify entered data is stored", "Search the list again", "The debit note is listed with its remark", mine != null, mine == null ? "" : of(mine, "tranno") + ", " + PATIENT_NAME + ", " + of(mine, "totalbillamount"), "The debit note is not listed.");
        return mine == null ? null : of(mine, "tranno");
    }

    private void decide(String no, String choice, String done) {
        dn.choose(no, choice);
        dn.letSave = true;
        String said;
        try { said = dn.confirmChoice(no, choice); } finally { dn.letSave = false; }
        result(choice + " - verify success message", "Select " + choice + " on " + no + " and click Confirm", "A message says that the debit note is " + done, said.toLowerCase().contains(done), "Message shown: \"" + said + "\"", "Message shown: \"" + said + "\".");
        JsonObject now = year().stream().filter(o -> of(o, "tranno").equals(no)).findFirst().orElse(null);
        String by = now == null ? "" : of(now, choice.equals("Approve") ? "approvedby" : "verifiedby");
        result(choice + " - verify it is stored", "Search again", "The list shows who " + done + " it", !by.isEmpty(), no + ": " + done + " by " + by, "The decision is not shown in the list.");
    }
}
