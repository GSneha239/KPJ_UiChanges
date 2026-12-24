package com.kpj.tests.AncillaryServices_page.MRD_page;

import com.kpj.pages.PatientActionScreen;
import com.kpj.tests.PatientActionFlow;

/**
 * Ancillary Services &gt; MRD &gt; Outpatient Queue Management (menu entry "Queue Management"): the list with its tabs and searches,
 * then every button below it for one test patient chosen from the 1 year list. No other patient is changed.
 */
public class OutPatientQueueManagementReadOnlyTest extends PatientActionFlow {

    /** The patient the buttons are used for: -Doq.mrn, or else the first listed patient with TEST in the name. */
    private String mrn = System.getProperty("oq.mrn", "");

    public OutPatientQueueManagementReadOnlyTest() { super("Ancillary Services_MRD_Outpatient Queue Management"); }

    public static void main(String[] args) { OutPatientQueueManagementReadOnlyTest t = new OutPatientQueueManagementReadOnlyTest(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private String doctor = "", room = "";

    @Override
    protected void body() {
        meta("Ancillary Services - MRD - Outpatient Queue Management", "Ancillary Services > MRD > Queue Management",
                "List the visits of 1 year, search one patient, then select one test patient and use every button: enter the details, save, verify the message and the stored details.");
        // the Emergency queue has the same windows; -Doq.emergency=true runs the buttons there
        list = Boolean.getBoolean("oq.emergency") ? new PatientActionScreen(page, "Emergency", "", "Queue Management", "/emergency/queue", "oq", "patientname")
                : new PatientActionScreen(page, "Queue Management", "/opd/queue/mrd", "oq", "patientname");
        list.useHospitalTime();
        if (System.getProperty("actions") == null) { checkList(list); if (!list.onScreen()) return; }
        else { signIn(); if (!open(list)) return; list.enterDates(); }

        action("tabs", () -> {
            list.enter("oq-mrn", "", "MRN");
            for (String tab : new String[]{"Closed Visit", "Active Patient"}) {
                int n = list.openTab(tab);
                result("Tab " + tab, "Click " + tab + " and Search with the 1 year date range", "The tab opens and lists its visits", n >= 0 && list.ok(), n == 0 ? "The tab opened. No visit has this status in the last 1 year" : n + " visit(s) shown on this page", "The list did not load.");
            }
        });

        if (mrn.isEmpty()) {
            list.enter("oq-mrn", "", "MRN");
            list.openTab("Active Patient");
            java.util.List<String> mrns = list.column("MRN"), names = list.column("Patient Name");
            for (int i = 0; i < mrns.size() && i < names.size() && mrn.isEmpty(); i++) if (names.get(i).toUpperCase().matches(".*\\bTEST\\b.*") && java.util.Collections.frequency(mrns, mrns.get(i)) == 1) mrn = mrns.get(i);
        }
        String row = mrn.isEmpty() ? "" : list.showPatient(mrn);
        if (row.isEmpty()) {
            manual("Buttons below the list", "Select a test patient from the 1 year list", "A test patient with an open visit is listed", "Not tested: no test patient with an open visit is listed.");
            addSummary("Result", "The list works. The buttons below the list were NOT tested, because no test patient with an open visit is listed");
            return;
        }
        result("Select one patient from the list", "Search with the 1 year date range, choose a test patient and search MRN " + mrn, "The open visit of the patient is listed", true, row, "");

        saveFlow("Change Doctor", () -> {
            list.waitSelected("cd-doc", 10);
            return "Doctor " + (doctor = pickOther("Doctor", "cd-doc"));
        }, "Save", "the current doctor", () -> "Current Doctor " + list.waitSelected("cd-doc", 10), t -> t.endsWith(doctor));
        todayOnly();

        saveFlow("Patient Task", list::fillTask, "Save", "the task", () -> list.windowRow("Automation task " + list.stamp), r -> !r.isEmpty() && !r.contains("Not saved"));
        saveFlow("Company Approved Amount", list::fillApprovedAmount, "Save", "GL Reference No. GL" + list.stamp, () -> list.windowRow("GL" + list.stamp), r -> !r.isEmpty());
        saveFlow("Medico Legal Case", list::fillLegalCase, "Save", "Docket No", () -> list.shown("mlc-dk", "DK"), d -> d.equals("DK" + list.stamp));

        saveFlow("Fall Risk Assessment", () -> {
            var yes = answers("YES");
            var no = answers("NO");
            int questions = yes.count();
            for (int i = 0; i < questions; i++) { (i == 0 ? yes : no).nth(i).click(); page.waitForTimeout(300); }
            var boxes = list.inWindow("input[type=checkbox]:visible");
            if (questions == 0 || boxes.count() == 0) list.problems.add("the questions or the check list are missing"); else boxes.nth(1).setChecked(true);
            return "Answered YES to question 1 and NO to the other " + (questions - 1) + ", selected 1 check list item; " + risk();
        }, "Apply", "the risk", this::risk, t -> t.equals("Risk High risk"));

        fileFlow("Request MRD File", "Return MRD File");

        action("Consent/Forms", () -> { if (opened("Consent/Forms")) fillAndSave("Consent/Forms", () -> "Form " + list.pick("cf-form", "AMBULATION|ACUTE PAIN", "Forms"), "Save"); });
        window("View Consent/Form", "The consent forms of the patient are listed", () -> list.searchConsents("vc-fd", "vc-td"), t -> t.matches(".*Consent/Forms List \\d+ Records?") && list.ok());
        otherScreen("View Details", "The registration details of the patient open", "/registration", mrn);

        message("Referred Patients", "No referred patients", "This patient was not referred, so there is nothing to list.");
        message("Patient Record History", "UUID Not Found", "This patient has no archive number (UUID), so there is no archive to open.");
        convertCharges();
        action("New Case", () -> {
            boolean on = list.enabled("New Case");
            if (!on) manual("New Case", "Select the patient and look at New Case", "The button is available for a new case", "The button is disabled for this visit.");
            else message("New Case", "", "");
        });

        closeAndRevoke();
        cancel();
        addSummary("Test patient", mrn);
        summary();
    }

    /** The app allows these buttons only when the date range is today, so this is the one place that does not use 1 year. */
    private void todayOnly() {
        String[] buttons = {"Generate Queue", "Call for Triage", "Call Patient"};
        String only = System.getProperty("actions", "").toLowerCase();
        if (!only.isEmpty() && java.util.Arrays.stream(buttons).noneMatch(x -> java.util.List.of(only.split(",")).contains(x.toLowerCase()))) return;
        list.enterDate("oq-from", list.now(), "From Date");
        list.enterDate("oq-to", list.now(), "To Date");
        boolean visit = !list.showPatient(mrn).isEmpty();
        for (String button : buttons) {
            if (!visit) {
                action(button, () -> manual(button, "Set the date range to today and Search", "A visit of today is listed for the test patient",
                        "Not tested: the app allows " + button + " only for a visit of today (\"Please select Today's date\"), and the test patient has no visit today."));
            } else if (button.equals("Call Patient")) {
                message(button, "queue|room|token", "The patient has no queue number to call.");
            } else {
                saveFlow(button, () -> {
                    java.util.List<String> rooms = list.inWindow("#tk-cab option").allInnerTexts();
                    String wanted = rooms.get(1 + Integer.parseInt(list.stamp) % Math.max(1, rooms.size() - 1)).trim();
                    return "Consultation Room " + (room = list.pick("tk-cab", "^" + java.util.regex.Pattern.quote(wanted) + "$", "Consultation Room"));
                }, "Save", "the consultation room", () -> list.waitSelected("tk-cab", 8), r -> r.equals(room));
            }
        }
        list.enterDates();
        list.showPatient(mrn);
    }

    private com.microsoft.playwright.Locator answers(String text) {
        return list.inWindow("button:visible").filter(new com.microsoft.playwright.Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*" + text + "\\s*$")));
    }

    private String risk() { return list.windowText().replaceAll("(?s).*(Risk (Not high|High) risk).*", "$1"); }

    /** Selects a value that is not the current one in a list of the window. */
    private String pickOther(String what, String id) {
        var box = page.locator("#" + id);
        String now = String.valueOf(box.evaluate("e => e.options[e.selectedIndex]?.text || ''")).trim();
        java.util.List<String> names = box.locator("option").allInnerTexts();
        for (int i = 0; i < names.size(); i++) {
            String n = names.get(i).trim();
            if (n.isEmpty() || n.equals(now) || n.matches("(?i)-*\\s*(select|favourite).*")) continue;
            box.selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(i));
            page.waitForTimeout(800);
            return n;
        }
        list.problems.add(what + " has no other value to select");
        return "";
    }

    /** The button asks for a confirmation and then converts at once. */
    private void convertCharges() {
        String button = "Convert IPD Charges";
        action(button, () -> {
            boolean asked = list.openWindow(button);
            String question = asked ? list.windowText() : "";
            if (asked) list.saveWindow(list.inWindow("button:visible:has-text('Yes')").count() > 0 ? "Yes" : "Save");
            String said = list.lastToast;
            if (said.matches("(?is).*(no .*charge|not found|no record).*")) manual(button, "Click " + button + (asked ? " and confirm" : ""), "The inpatient charges are converted", "This patient has no inpatient charge to convert. Message shown: \"" + said + "\"");
            else result(button, "Click " + button + (asked ? " and confirm \"" + question + "\"" : ""), "A success message appears", said.toLowerCase().contains("success"), "Message shown: \"" + said + "\"", "The charges were not converted.");
        });
    }

    private String remark(String what) {
        if (page.locator("#vs-type").count() > 0) return "Discharge Type " + list.pick("vs-type", "^HOME$", "Discharge Type");
        var box = list.inWindow("textarea:visible");
        if (box.count() == 0) { list.problems.add("the window has no remark"); return ""; }
        box.first().fill("Automation " + what + " " + list.stamp);
        return "Remark Automation " + what + " " + list.stamp;
    }

    /** Closes the visit and opens it again, so the patient can be used in the next run. */
    private void closeAndRevoke() {
        action("Close Visit", () -> {
            if (!opened("Close Visit") || !fillAndSave("Close Visit", () -> remark("close"), "Save")) return;
            list.closeWindow();
            page.waitForTimeout(2500);
            int n = list.openTab("Closed Visit");
            result("Close Visit - verify the visit is closed", "Click the Closed Visit tab and Search", "The visit is listed as closed", n > 0 && list.column("MRN").contains(mrn), "The visit is listed in Closed Visit", "The visit is not listed in Closed Visit.");
            if (!opened("Revoke Visit") || !fillAndSave("Revoke Visit", () -> remark("revoke"), "Save")) return;
            list.closeWindow();
            page.waitForTimeout(2500);
            n = list.openTab("Active Patient");
            result("Revoke Visit - verify the visit is open again", "Click the Active Patient tab and Search", "The visit is listed as active again", n > 0 && list.column("MRN").contains(mrn), "The visit is listed in Active Patient", "The visit is not listed in Active Patient.");
        });
    }

    /** Looks at the reasons only: a cancelled visit cannot be opened again, so the next run would have no test visit. */
    private void cancel() {
        action("Cancel Visit", () -> {
            if (!opened("Cancel Visit")) return;
            String reason = list.pick("cv-r", "", "Reason");
            result("Cancel Visit - reasons", "Open the Reason list", "A cancellation reason can be selected", !reason.isEmpty(), "Reason \"" + reason + "\" can be selected", "The Reason list has no values, so a visit cannot be cancelled.");
            if (!reason.isEmpty()) manual("Cancel Visit - save", "Not clicked", "The visit is cancelled", "Not saved: a cancelled visit cannot be opened again, and the next run needs this visit.");
        });
    }
}
