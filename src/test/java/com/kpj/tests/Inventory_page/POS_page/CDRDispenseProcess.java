package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.PurchaseUi;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Inventory &gt; Point Of Sale &gt; CDR Dispense Process: the search and its checks, a prescription's drugs, labels and lists. Dispensing is not saved on other people's prescriptions. */
public class CDRDispenseProcess extends DevHisBase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public CDRDispenseProcess() { super("POS_CDRDispenseProcess"); }

    public static void main(String[] args) {
        CDRDispenseProcess t = new CDRDispenseProcess();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private boolean check(String name, String action, String expected, boolean ok, String actual) {
        step(page, name, action, expected, actual == null || actual.isEmpty() ? "Nothing was shown" : actual, ok ? "PASS" : "FAIL");
        return ok;
    }

    private void skipped(String name, String action, String expected, String reason) { step(page, name, action, expected, reason, "SKIPPED"); }

    /** Judges the report tab opened by the last click and closes it. */
    private void report(String name, String action, int tabsBefore, PurchaseUi ui) {
        PdfReport.Result r = PdfReport.capture(page, tabsBefore, 20000);
        String expected = "The report opens in a new tab and carries content";
        if (r.png != null && r.png.length > 0) step(r.png, name, action, expected, r.diagnostics, r.blank ? "FAIL" : "PASS");
        else step(page, name, action, expected, r.diagnostics, r.blank ? "FAIL" : "PASS");
        ui.closeOtherTabs();
    }

    @Override
    protected void body() {
        String mrn = System.getProperty("mrn", "1100338867");
        String store = System.getProperty("pos.store", "Pharmacy Main Store");
        String item = System.getProperty("pos.item", "Panadol"), code = System.getProperty("pos.code", "PH10000000");
        String today = LocalDate.now().format(DAY), wide = LocalDate.now().minusMonths(2).format(DAY);

        meta("CDR Dispense Process", "Inventory > Point Of Sale > CDR Dispense Process", "&#9888; Saves a REAL prescription for a test patient in the EMR, then screens, packs, checks and dispenses it. The prescriptions of other patients are only opened and printed.");

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        com.kpj.pages.Inventory_page.POS_page.CDRDispenseProcess cdr = new com.kpj.pages.Inventory_page.POS_page.CDRDispenseProcess(page);
        PurchaseUi ui = cdr.ui;

        // ---- a prescription of our own
        com.kpj.pages.Inventory_page.POS_page.EmrPrescription emr = new com.kpj.pages.Inventory_page.POS_page.EmrPrescription(page, ui);
        String missing = emr.openPatient(mrn);
        boolean prescribed = false;
        if (check("[EMR] Open the test patient", "Nursing Station -> EMR Workspace, MRN " + mrn + ", a visit with a doctor, tag Normal EMR, No Known Drug Allergy", "The patient's EMR opens", missing.isEmpty(), missing.isEmpty() ? "Opened" : missing)) {
            String said = emr.prescribe(store, item + " tab", "3");
            prescribed = emr.status == 200;
            check("[EMR] Additional Instruction after choosing a drug", "Choose " + item + " Tab in Drug Name", "Additional Instruction is empty", emr.defaultInstruction.isEmpty(),
                    emr.defaultInstruction.isEmpty() ? "Empty" : "The screen fills in \"" + emr.defaultInstruction + "\"; Save then shows Error (400) unless it is replaced");
            check("[EMR] Save a prescription to dispense", "CPOE Prescription: Regular Prescription, " + store + ", " + item + " Tab, Oral, 1 TABLET, OD, 3 DAY(S), quantity 3, Additional Instruction After food, Add, Save", "The prescription is saved", prescribed, said + " " + emr.number + " [server answered " + emr.status + "]");
        }
        if (prescribed && !emr.number.isEmpty()) dispenseOwn(cdr, ui, mrn, store, emr.number);
        else skipped("Screen, pack, check and dispense our own prescription", "Dispense Process", "It is dispensed", "The EMR did not save a prescription, so there is none of our own to dispense");
        if (!check("Open CDR Dispense Process", "Click Inventory -> Point Of Sale -> CDR Dispense Process", "The screen is shown", cdr.open(), page.url())) return;
        String dates = ui.value("#mo-from") + " - " + ui.value("#mo-to");
        check("Default dates", "Look at From Date and To Date", "Both are today", dates.equals(today + " - " + today), dates);
        String unknown = ui.findPatient("#mo-mrn", "999999999999");
        check("MRN that does not exist", "Enter MRN 999999999999, Find Patient", "Patient Not Found", unknown.toLowerCase().contains("not found"), unknown);
        page.locator("#mo-mrn").fill("");
        int people = ui.patientPopup("Linda Carter");
        check("Search Patient popup", "Click Search Patient, type Linda Carter, Search", "Patients are listed", people > 0, people + " patient(s)");

        // ---- mandatory fields
        String message = cdr.searchMessage();
        check("Search without a Dispensing Store", "Click Search", "Please Select Dispensing Store", message.toLowerCase().contains("dispensing store"), message);
        check("The Advanced Filter opens by itself", "Look at the filter", "Dispensing Store is shown", cdr.advancedShown(), cdr.advancedShown() ? "Shown" : "");
        if (!cdr.advancedShown()) { cdr.advanced().click(); ui.pause(1000); }
        String chosen = ui.choose("mo-dstore", 0, store);
        check("Select Dispensing Store", "Select " + store, "It is selected", chosen.contains(store), chosen);
        message = cdr.searchMessage();
        check("Search without a Progress", "Click Search", "Please Select Progress", message.toLowerCase().contains("progress"), message);
        String progress = ui.choose("mo-progress", 0, "Screening");
        check("Select Progress", "Select Screening", "It is selected", progress.equals("Screening"), progress);

        // ---- search
        String from = ui.pickDate("mo-from", wide);
        check("Pick From Date two months back", "Pick " + wide + " in the calendar", "It is shown", from.equals(wide), from);
        for (String type : new String[]{"OPD", "IPD", "ALL"}) {
            boolean clicked = ui.option("", type);
            boolean answered = cdr.search();
            boolean alive = cdr.responds(60000);
            if (!alive) { step((byte[]) null, "[Screening] Search " + type, "Choose " + type + ", Search", "The list is shown", "The screen stopped responding", "FAIL"); return; }
            check("[Screening] Search " + type, "Choose " + type + ", Search", "The server answers and the list is shown", clicked && answered && alive, "Server answered " + ui.searchStatus + (alive ? ", " + cdr.count() : ", the screen stopped responding"));
            if (!alive) return;
        }
        page.locator("#mo-mrn").fill(mrn);
        cdr.search();
        String own = cdr.count();
        check("[Screening] Search by MRN", "Enter MRN " + mrn + ", Search", "The server answers", ui.searchStatus == 200, own);
        page.locator("#mo-mrn").fill("");
        ui.choose("mo-progress", 0, "Screening");
        cdr.search();
        if (cdr.rows().count() > 0) onPrescription(cdr, ui, "Screening");
        else if (labelsChecked) addSummary("CDR list, Screening", "No prescription waits in " + store + " from " + from + " to " + today + "; labels and lists were opened on Dispense Process");
        else skipped("[Screening] A prescription's drugs, labels and lists", "Tick a prescription", "They open", "No prescription is waiting for screening in " + store + " from " + from + " to " + today);

        boolean hidden = false;
        if (cdr.advanced().count() > 0) { cdr.advanced().click(); ui.pause(1000); hidden = !cdr.advancedShown(); cdr.advanced().click(); ui.pause(1000); }
        check("[Button] Hide / Show Advanced Filter", "Click it twice", "The filter closes and opens", hidden && cdr.advancedShown(), hidden ? "Closed, then " + (cdr.advancedShown() ? "opened" : "not opened") : "It did not close");

        // ---- Dispensing: a short range first, the wide one freezes the screen
        String week = LocalDate.now().minusDays(7).format(DAY);
        ui.pickDate("mo-from", week);
        ui.choose("mo-progress", 0, "Dispensing");
        boolean answered = cdr.search();
        if (!cdr.responds(20000)) { frozen("[Dispensing] Search", week + " - " + today); return; }
        check("[Dispensing] Search", "Progress Dispensing, " + week + " - " + today + ", Search", "The list is shown", answered, "Server answered " + ui.searchStatus + ", " + cdr.count());
        if (cdr.rows().count() > 0) onPrescription(cdr, ui, "Dispensing");
        else skipped("[Dispensing] A prescription's drugs, labels and lists", "Tick a prescription", "They open", "No prescription is waiting for dispensing in " + store + " from " + week + " to " + today);
        cdr.press("Clear");
        ui.pause(1500);
        String after = ui.chosen("mo-progress") + " " + ui.value("#mo-from");
        check("[Button] Clear", "Click Clear", "Progress is empty and From Date is today again", !after.contains("Dispensing") && after.contains(today), after);

        // ---- last step: when the screen freezes, nothing can follow it
        if (!cdr.advancedShown()) { cdr.advanced().click(); ui.pause(1000); }
        ui.choose("mo-dstore", 0, store);
        ui.pickDate("mo-from", wide);
        ui.choose("mo-progress", 0, "Dispensing");
        cdr.search();
        if (!cdr.responds(30000)) { frozen("[Dispensing] Search two months", wide + " - " + today); return; }
        check("[Dispensing] Search two months", "Progress Dispensing, " + wide + " - " + today + ", Search", "The list is shown", ui.searchStatus == 200, cdr.count());
    }

    /** Reported without a screenshot: a frozen page never answers the screenshot call. */
    private void frozen(String name, String range) {
        step((byte[]) null, name, "Progress Dispensing, " + range + ", Search", "The list is shown", "The screen stopped responding after Search", "FAIL");
    }

    /** True once the labels and lists of our own prescription were opened on Dispense Process. */
    private boolean labelsChecked;

    /** Inventory &gt; Point Of Sale &gt; Dispense Process: Screened, Save, Packed, Checked, Dispensed on the prescription just written. */
    private void dispenseOwn(com.kpj.pages.Inventory_page.POS_page.CDRDispenseProcess cdr, PurchaseUi ui, String mrn, String store, String no) {
        String at = "[Dispense Process] ";
        if (!check(at + "Open", "Click Inventory -> Point Of Sale -> Dispense Process", "The screen is shown", cdr.openDispense(), page.url())) return;
        if (!cdr.advancedShown()) { cdr.advanced().click(); ui.pause(1000); }
        String chosen = ui.choose("mo-dstore", 0, store);
        check(at + "Select Dispensing Store", "Select " + store, "It is selected", chosen.contains(store), chosen);
        if (!check(at + "Find the prescription", "MRN " + mrn + ", Progress Screening, Search", no + " is listed", cdr.listed(mrn, "Screening", no), cdr.count())) return;
        if (!check(at + "Tick the prescription", "Tick " + no, "Its drug is shown", cdr.tick(no), no)) return;
        String said = cdr.stage("Screened", no);
        check(at + "Tick Screened; verify success toast message", "Tick Screened on the drug", "Prescription screened successfully", PurchaseUi.isSuccess(said), said + " [" + ui.lastHttp + "]");
        cdr.listed(mrn, "Screening", no);
        cdr.tick(no);
        if (!check(at + "The drug is screened", "Search again, tick " + no, "Screened is ticked", cdr.done("Screened"), cdr.done("Screened") ? "Ticked" : "Not ticked")) return;
        said = cdr.saveAll();
        check(at + "Click Save; verify success toast message", "Tick the drug, Save", "Item sale done successfully", PurchaseUi.isSuccess(said) || said.toLowerCase().contains("successfully"), said + " [" + ui.lastHttp + "]");
        if (!check(at + "The prescription moves to Dispensing", "MRN " + mrn + ", Progress Dispensing, Search", no + " is listed", cdr.listed(mrn, "Dispensing", no), cdr.count())) return;
        cdr.tick(no);
        for (String stage : new String[]{"Packed", "Checked", "Dispensed"}) {
            said = cdr.stage(stage, no);
            if (!check(at + "Tick " + stage + "; verify success toast message", "Tick " + stage + " on the drug", "A success message, and the box stays ticked", said.toLowerCase().contains("successfully") && cdr.done(stage), said + " [" + ui.lastHttp + "]")) return;
        }
        check(at + "The prescription is completed", "MRN " + mrn + ", Progress Dispense Process Completed, Search", no + " is listed", cdr.listed(mrn, "Dispense Process Completed", no), cdr.count());
        addSummary("Dispensed", no);
        // the lists are printed for a dispensed prescription only
        if (check(at + "Tick the dispensed prescription", "Tick " + no, "Its drug is shown", cdr.tick(no), no)) { labelsAndLists(cdr, ui, at); labelsChecked = true; }
    }

    /** Works on the first listed prescription of another patient; saves nothing on it. */
    private void onPrescription(com.kpj.pages.Inventory_page.POS_page.CDRDispenseProcess cdr, PurchaseUi ui, String progress) {
        String at = "[" + progress + "] ";
        boolean open = cdr.enabled("Print");
        String none = open ? cdr.press("Print") : "Print is greyed out until a prescription is ticked";
        check(at + "Print with nothing ticked", "Click Print", "Print is locked, or a message asks for a prescription", !open || none.toLowerCase().contains("select"), none);
        String no = cdr.prescription(0);
        boolean loaded = cdr.tick(0);
        if (!check(at + "Tick a prescription", "Tick " + no, "Its drugs are loaded", loaded && cdr.responds(60000), no)) return;
        labelsAndLists(cdr, ui, at);
    }

    /** Drug Label, Dispense List, Medication Summary and Print of the ticked prescription. */
    private void labelsAndLists(com.kpj.pages.Inventory_page.POS_page.CDRDispenseProcess cdr, PurchaseUi ui, String at) {
        String language = cdr.labelLanguage();
        check(at + "Select the label language", "Choose the first language", "It is selected", !language.isEmpty(), language);
        for (String b : new String[]{"Drug Label", "Dispense List", "Medication Summary", "Print"}) {
            if (cdr.ui.action(b).count() == 0) continue;   // Dispense Process has no Medication Summary or Print; the CDR screen has
            if (!cdr.enabled(b)) { skipped(at + b, "Click " + b, "The report opens", "The button is locked for this prescription"); continue; }
            int tabs = page.context().pages().size();
            String m = cdr.press(b);
            if (m.isEmpty()) report(at + b, "Click " + b, tabs, ui);
            else { check(at + b, "Click " + b, "The report opens, or a message says what is missing", m.toLowerCase().contains("select") || m.toLowerCase().contains("please"), m); ui.closeOtherTabs(); }
        }

    }
}
