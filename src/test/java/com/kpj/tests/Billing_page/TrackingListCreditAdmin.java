package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.pages.Billing_page.TrackingListCreditAdmin.Bill;
import com.kpj.tests.BillingFlow;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static com.kpj.pages.Billing_page.TrackingListCreditAdmin.NEW;
import static com.kpj.pages.Billing_page.TrackingListCreditAdmin.TRACKED;

/**
 * Billing &gt; Tracking List For Credit Admin of the redesigned nHIS UI: both lists, every filter, the patient searches, the Remark, Reminder and
 * Demand letter windows, the help desk and the export.
 *
 * <p>SAVES on every run: the first bill on "Tracking for credit admin" (or {@code -Dtcc.bill=}) gets a follow-up, is given to another person, and gets a remark
 * and both letters. {@code -Dtcc.person=} and {@code -Dtcc.other=} choose the two people. An e-mail is never sent.</p>
 */
public class TrackingListCreditAdmin extends BillingFlow {

    private static final String PERSON = System.getProperty("tcc.person", "Sandhya"), OTHER = System.getProperty("tcc.other", "Sancy Admin");

    private com.kpj.pages.Billing_page.TrackingListCreditAdmin tc;
    private List<Bill> bills = List.of(), tracked = List.of();
    /** The bill that is followed up in this run, and its patient. */
    private String bill = System.getProperty("tcc.bill", ""), billMrn = "";

    public TrackingListCreditAdmin() { super("Billing_Tracking list for credit admin (self pay)"); }

    public static void main(String[] args) {
        TrackingListCreditAdmin t = new TrackingListCreditAdmin();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Billing - Tracking list for credit admin (self pay)", "Billing > Tracking List For Credit Admin", "Search the unpaid self-pay bills in every way, check both lists, the Remark, Reminder and Demand letter windows, the help desk and the export; follow up one bill, with a remark and both letters.");
        tc = new com.kpj.pages.Billing_page.TrackingListCreditAdmin(page);
        if (!start(tc)) return;
        tc.guard();
        action("messages", this::messages);
        action("search", this::searchYear);
        if (!bills.isEmpty()) { action("details", this::details); action("save checks", this::saveChecks); }
        if (!tracked.isEmpty()) { action("tracked", this::trackedList); windows(); action("help desk", this::helpDesk); }
        action("export", this::exports);
        action("patient", this::patientSearch);
        action("filters", this::filters);
        if (!bills.isEmpty()) action("follow up", this::followUp);
        manual("Send email", "Look for Send email in the Reminder and Demand letter windows; it is not clicked", "The letter is sent to the patient", "Send email was not clicked, because it would send a letter to a patient.");
        summary();
    }

    private void messages() {
        result("Values when the page opens", "Look at the filters and the lists", "Both dates show today", tc.value("cat-from").equals(tc.value("cat-to")) && !tc.value("cat-from").isEmpty(), "From Date and To Date " + tc.value("cat-from") + ", " + tc.count(NEW) + " and " + tc.count(TRACKED) + " bill(s)", "From Date shows \"" + tc.value("cat-from") + "\" and To Date shows \"" + tc.value("cat-to") + "\".");
        for (String b : List.of("Save", "Update")) {
            String said = tc.tapAndWait(b, 4000);
            result(b + " without a bill", "Click " + b + " with no bill selected", "A message asks to select a bill", said.toLowerCase().contains("select bill"), "Message shown: \"" + said + "\"", "No message was shown.");
        }
    }

    private void searchYear() {
        String dates = tc.lastYear("cat-from", "cat-to");
        boolean ok = tc.ok() && tc.searchBills();
        bills = tc.bills; tracked = tc.tracked;
        result("Search with a date range of 1 year", "Enter a date range of 1 year and click Search", "The unpaid bills are listed", ok && !bills.isEmpty() && tc.count(NEW) == bills.size() && tc.count(TRACKED) == tracked.size(),
                dates + ". " + bills.size() + " bill(s) in " + NEW + ", " + tracked.size() + " in " + TRACKED + ". First: " + first(tc.rows()), "No bills are listed, or the number on the tabs is different.");
        tabs(NEW, TRACKED);
    }

    private void details() {
        List<String> wrong = new ArrayList<>();
        for (List<Bill> list : List.of(bills, tracked)) for (Bill b : list)
            if (Math.abs(b.total() - b.concession() + b.tax() - b.net()) > 0.02 || Math.abs(b.self() + b.payor() - b.net()) > 0.02 || b.balance() <= 0 || b.balance() > b.self() + 0.02) wrong.add(b.number());
        result("Amounts of the bills", "Check net amount, self pay, payor pay and self balance of each bill", "The amounts add up and every bill has a balance", wrong.isEmpty(), "The amounts of all " + (bills.size() + tracked.size()) + " records add up, such as " + bills.get(0).number() + " (net " + bills.get(0).net() + ", self balance " + bills.get(0).balance() + ")", "The amounts do not add up in " + String.join(", ", wrong) + ".");
    }

    /** What Save does with missing details; the request itself is stopped, so nothing is stored. */
    private void saveChecks() {
        tc.openTabNamed(NEW);
        String bill = bills.get(0).number();
        tc.fresh();
        boolean on = tc.select(bill);
        result("Select a bill", "Select bill " + bill, "The bill is selected", on, "Bill " + bill + " is selected, Follow-up assigned to: " + tc.person(bill), "The bill was not selected.");
        sent("Save without a person", "Select bill " + bill + ", leave Follow-up assigned to empty and click Save", "A message asks to select a person", "Save", "The follow-up is sent to be saved without a person");
    }

    private void trackedList() {
        tc.openTabNamed(TRACKED);
        String bill = tracked.get(0).number();
        tc.fresh();
        boolean on = tc.select(bill);
        if (tracked.size() > 1) {
            tc.selectSecond();
            result("Select one bill at a time", "Select one bill, then another", "Only the last one stays selected", on && tc.selected() == 1, "1 bill is selected", tc.selected() + " bills are selected.");
        }
    }

    private void sent(String name, String how, String expected, String button, String bad) {
        int before = tc.stopped.size();
        String said = tc.tapAndWait(button, 4000);
        boolean asked = tc.stopped.size() > before;
        if (asked) { tc.lastToast = ""; tc.toastPng = null; } // the message is only about the save that this test stopped
        result(name, how, expected, !asked && !said.isEmpty(), "Message shown: \"" + said + "\"", asked ? bad + ". This test stopped it, so nothing was saved." : "Nothing happens and no message is shown.");
    }

    private void windows() {
        String bill = tracked.get(0).number();
        for (String[] w : new String[][]{{"Remark", "Remark"}, {"Reminder letter", "Reminder"}, {"Demand letter", "Demand letter"}}) action(w[1], () -> {
            tc.openTabNamed(TRACKED);
            if (!result(w[1] + " - open the window", "Select bill " + bill + " and click " + w[1], "The window opens with the patient's details", tc.open(w[0], bill) && tc.windowText().contains(tracked.get(0).mrn()), "The window opened: " + BillingPageScreen.cut(tc.windowText(), 150), "The window did not open, or it does not show the patient.")) return;
            int before = tc.stopped.size();
            String said = tc.written().isEmpty() ? tc.saveEmpty() : "the window already has a text";
            result(w[1] + " - save without a text", "Leave the text empty and click Save", "A message asks to enter the text", tc.stopped.size() == before && !said.isEmpty(), "Message shown: \"" + said + "\"", tc.stopped.size() > before ? "The empty text is sent to be saved. This test stopped it." : "Nothing happens and no message is shown.");
            if (w[0].equals("Remark")) result("Remark - View remark", "Click View remark", "The saved remarks are shown", tc.windowTab("View remark"), BillingPageScreen.cut(tc.windowText(), 200), "View remark did not open.");
            tc.closeWindow();
            result(w[1] + " - Close", "Click Close", "The window closes", tc.windowText().isEmpty(), "The window closed", "The window is still open.");
        });
    }

    private void helpDesk() {
        tc.openTabNamed(TRACKED);
        Bill b = tracked.get(0);
        String shown = tc.helpDesk(b.number());
        result("Patient help desk", "Select bill " + b.number() + " and click Patient help desk", "The page of the patient opens in a new tab", shown.contains(b.mrn()), "A new tab opened: " + BillingPageScreen.cut(shown, 170), "The page of the patient " + b.mrn() + " did not open.");
    }

    private void exports() {
        for (String tab : List.of(NEW, TRACKED)) {
            List<Bill> list = tab.equals(NEW) ? bills : tracked;
            tc.openTabNamed(tab);
            List<List<String>> file = tc.export();
            String have = file == null ? "" : file.stream().filter(r -> r.size() > 10 && !r.contains("Bill No")).map(r -> r.get(1) + " " + num(r.get(9))).collect(Collectors.joining(", "));
            String want = list.stream().map(b -> b.number() + " " + num(String.valueOf(b.net()))).collect(Collectors.joining(", "));
            result("Export to Excel - " + tab, "Open the tab " + tab + " and click Export to Excel", "The file has the same bills and net amounts as the list", file != null && have.equals(want), "The file has the same " + list.size() + " bill(s)", file == null ? "No file was downloaded." : "The file has other bills than the list. In the file: " + BillingPageScreen.cut(have, 200) + ". In the list: " + BillingPageScreen.cut(want, 200) + ".");
        }
    }

    private static String num(String s) { try { return String.format("%.2f", Double.parseDouble(s)); } catch (NumberFormatException e) { return s; } }

    private void patientSearch() {
        String said;
        tc.mrn("");
        said = tc.tapAndWait("Find patient", 5000);
        result("Find patient without an MRN", "Leave MRN empty and click Find patient", "A message asks for the MRN", said.toLowerCase().contains("enter mrn"), "Message shown: \"" + said + "\"", "No message was shown.");
        tc.mrn("9999999999");
        said = tc.tapAndWait("Find patient", 5000);
        result("Find patient with an unknown MRN", "Enter 9999999999 and click Find patient", "A message says that the patient is not found", said.toLowerCase().contains("not found"), "Message shown: \"" + said + "\"", "No message was shown.");
        tc.mrn(OUTPATIENT);
        tc.tap("Find patient");
        for (int i = 0; i < 20 && !tc.text().contains("MRN: " + OUTPATIENT); i++) page.waitForTimeout(250);
        result("Find patient", "Enter MRN " + OUTPATIENT + " and click Find patient", "The details of the patient are shown", tc.text().contains("MRN: " + OUTPATIENT), tc.find("(Name : .{5,90})"), "The details of the patient are not shown.");
        String mrn = bills.isEmpty() ? OUTPATIENT : bills.get(0).mrn();
        tc.mrn("");
        boolean open = tc.pressOnScreen("Search patient");
        String found = open ? tc.pickPatient(mrn) : "";
        result("Search patient", "Click Search patient, enter MRN " + mrn + ", click Search and select the patient", "The patient is filled in", !found.isEmpty() && tc.value("cat-mrn").equals(mrn), "Selected: " + BillingPageScreen.cut(found, 120), "The MRN box shows \"" + tc.value("cat-mrn") + "\".");
        if (bills.isEmpty()) return;
        boolean ok = tc.searchBills();
        List<Bill> all = new ArrayList<>(tc.bills); all.addAll(tc.tracked);
        String problem = String.join("; ", tc.problems);
        tc.openTabNamed(NEW);
        if (!problem.isEmpty()) tc.problems.add(problem);
        result("Search by MRN", "Click Search", "Only the bills of this patient are listed", ok && !tc.bills.isEmpty() && all.stream().allMatch(b -> b.mrn().equals(mrn)), all.size() + " bill(s): " + first(tc.rows()), "Other bills are listed too, or none.");
        tc.mrn(OUTPATIENT);
        ok = tc.searchBills();
        List<Bill> none = new ArrayList<>(tc.bills); none.addAll(tc.tracked);
        result("Search by MRN of another patient", "Enter MRN " + OUTPATIENT + " and click Search", "No bill of another patient is listed", ok && none.stream().allMatch(b -> b.mrn().equals(OUTPATIENT)), none.size() + " bill(s) listed", "Bills of other patients are listed.");
        tc.mrn("");
    }

    private void filters() {
        tc.mrn("");
        Bill b = tracked.stream().filter(x -> x.person() > 0).findFirst().orElse(null);
        if (b != null) {
            tc.searchBills();
            tc.openTabNamed(TRACKED);
            String name = tc.person(b.number());
            tc.option("cat-ato", name, "Assign to");
            boolean ok = tc.ok() && tc.searchBills();
            long nobody = tc.tracked.stream().filter(x -> x.person() == 0).count(), other = tc.tracked.stream().filter(x -> x.person() != b.person() && x.person() != 0).count();
            result("Filter by Assign to", "Select " + name + " in Assign to and click Search", "Only the bills assigned to " + name + " are in " + TRACKED, ok && !tc.tracked.isEmpty() && nobody + other == 0, tc.tracked.size() + " record(s), all assigned to " + name,
                    tc.tracked.size() + " records are listed: " + nobody + " are assigned to nobody and " + other + " to another person.");
            tc.clear("cat-ato");
        }
        tc.option("cat-aby", PERSON, "Assign by");
        boolean ok = tc.ok() && tc.searchBills();
        result("Filter by Assign by", "Select " + PERSON + " in Assign by and click Search", "Only the bills assigned by " + PERSON + " are in " + TRACKED, ok && !tc.asked.contains("\"assignById\":0") && tc.tracked.size() <= tracked.size(), tc.tracked.size() + " record(s) assigned by " + PERSON + ", and " + tracked.size() + " without this filter", "The filter was not used.");
        tc.clear("cat-aby");
        ok = tc.searchBills();
        result("Remove the filters", "Empty Assign to and Assign by and click Search", "All bills are listed again", ok && tc.bills.size() == bills.size() && tc.tracked.size() == tracked.size(), tc.bills.size() + " and " + tc.tracked.size() + " bill(s)", tc.bills.size() + " and " + tc.tracked.size() + " bills are listed, but " + bills.size() + " and " + tracked.size() + " before.");
    }

    /** The real flow, on one bill. */
    private void followUp() {
        tc.saving = true;
        try {
            Bill b = bills.stream().filter(x -> x.number().equals(bill)).findFirst().orElse(bills.get(0));
            bill = b.number();
            billMrn = b.mrn();
            tc.mrn(billMrn);
            tc.searchBills();
            tc.openTabNamed(NEW);
            tc.fresh();
            boolean on = tc.select(bill);
            String who = tc.assign(bill, PERSON);
            if (!result("Follow-up - select the bill and the person", "Select bill " + bill + " and " + PERSON, "The bill and the person are selected", on && who.equals(PERSON), bill + ", " + who, "The bill or the person could not be selected.")) return;
            tc.tapAndWait("Save", 20000);
            if (!saved(tc, "Follow-up - verify success toast message", "Click Save; read the message shown")) return;
            stored("Follow-up", PERSON);
            tc.select(bill);
            tc.assign(bill, OTHER);
            tc.tapAndWait("Update", 20000);
            if (saved(tc, "Update - verify success toast message", "Select " + OTHER + " and click Update; read the message shown")) stored("Update", OTHER);
            for (String[] w : new String[][]{{"Remark", "Remark"}, {"Reminder letter", "Reminder"}, {"Demand letter", "Demand letter"}}) {
                String text = "Test " + w[1].toLowerCase() + " " + tc.stamp;
                if (!tc.open(w[0], bill)) { result(w[1] + " - open the window again", "Click " + w[1], "The window opens", false, "", "The window did not open."); continue; }
                tc.write(text);
                tc.saveWindow("Save");
                if (!saved(tc, w[1] + " - verify success toast message", "Enter \"" + text + "\" and click Save; read the message shown")) continue;
                tc.closeWindow();
                tc.open(w[0], bill);
                if (w[0].equals("Remark")) tc.windowTab("View remark");
                result(w[1] + " - verify entered data is stored", "Open the window again", "The text is shown", tc.windowText().contains(text), "Stored: " + text, "The text is not shown, although it was saved.");
                tc.closeWindow();
            }
            saveAgain();
        } finally { tc.saving = false; }
    }

    /** Save, instead of Update, for a bill that is already followed up. */
    private void saveAgain() {
        tc.searchBills();
        long before = times();
        tc.openTabNamed(TRACKED);
        tc.select(bill);
        String said = tc.tapAndWait("Save", 20000);
        tc.searchBills();
        long now = times();
        tc.openTabNamed(TRACKED);
        tc.problems.clear(); tc.lastToast = "";
        result("Save on the Tracking list tab", "Select bill " + bill + " in " + TRACKED + " and click Save", "The bill stays in the list once", now == before, "Message shown: \"" + said + "\". The bill is listed " + now + " time(s), as before",
                "Message shown: \"" + said + "\". The bill is now listed " + now + " times, and " + before + " time(s) before.");
    }

    private long times() { return tc.tracked.stream().filter(b -> b.number().equals(bill)).count(); }

    private void stored(String name, String person) {
        tc.searchBills();
        boolean gone = tc.bills.stream().noneMatch(b -> b.number().equals(bill));
        tc.openTabNamed(TRACKED);
        String shown = tc.person(bill);
        result(name + " - verify entered data is stored", "Search again and look for " + bill + " in " + TRACKED, "The bill is assigned to " + person, gone && shown.equals(person), bill + " is assigned to " + shown, "The bill shows \"" + shown + "\"" + (gone ? "." : " and it is still in " + NEW + "."));
    }
}
