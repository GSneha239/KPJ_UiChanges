package com.kpj.tests.AncillaryServices_page.MRD_page;

import com.kpj.pages.PatientActionScreen;
import com.kpj.tests.PatientActionFlow;

/**
 * Ancillary Services &gt; MRD &gt; Occupancy List (menu entry "List View"): the list with its tabs and searches, then every button
 * below it for one admitted automation patient (-Docc.mrn). No other patient is ever selected.
 */
public class OccupancyListTest extends PatientActionFlow {

    /** An admitted automation patient; Ip.AdmissionUiTest admits a new one when it is needed. */
    private static final String MRN = System.getProperty("occ.mrn", "PRN-01-1340455");
    /** A second admitted automation patient without a planned discharge: a planned department must confirm before the patient can be discharged. */
    private static final String DISCHARGE_MRN = System.getProperty("occ.discharge.mrn", "PRN-01-1340456");
    private static final String[] TABS = {"All Patients", "New Admission", "Cancelled", "Non Presence", "MLC", "Discharged", "Pending Payor Status", "Closed Admission", "Bed Release", "VIP", "Deceased", "Current Admitted List"};

    public OccupancyListTest() { super("Ancillary Services_MRD_Occupancy List"); }

    public static void main(String[] args) { OccupancyListTest t = new OccupancyListTest(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Ancillary Services - MRD - Occupancy List", "Ancillary Services > MRD > List View (Occupancy List)",
                "List the admissions of 1 year in every tab, search one patient, then use every button for the automation patient " + MRN + ": enter the details, save, verify the message and the stored details.");
        list = new PatientActionScreen(page, "List View", "/ipd/admission-list/mrd", "el", "PatientName");
        list.useHospitalTime();
        if (System.getProperty("actions") == null) { checkList(list); if (!list.onScreen()) return; }
        else { signIn(); if (!open(list)) return; list.enterDates(); }

        action("tabs", () -> {
            list.enter("el-mrn", "", "MRN");
            for (String tab : TABS) {
                int n = list.openTab(tab);
                result("Tab " + tab, "Click " + tab + " and Search with the 1 year date range", "The tab opens and lists its patients", n >= 0 && list.ok(), n == 0 ? "The tab opened. No patient has this status in the last 1 year" : n + " patient(s) shown on this page", "The list did not load.");
            }
        });

        String row = list.showPatient(MRN);
        if (!result("Search the test patient", "Enter MRN " + MRN + " and click Search", "The admitted test patient is listed", !row.isEmpty(), row, "The test patient " + MRN + " is not in the list of admitted patients, so the buttons cannot be tested.")) { summary(); return; }

        saveFlow("Expected Discharge Date", () -> "Expected Discharge Date " + list.enterDate("ed-dt", list.now().plusDays(7), "Expected Discharge Date"), "Save", "the date",
                () -> list.shown("ed-dt", "/"), d -> d.equals(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").format(list.now().plusDays(7))));

        saveFlow("Plan Discharge", () -> {
            // the window opens with every pharmacy selected; one department is enough
            list.inWindow("tbody tr").first().waitFor();
            page.evaluate("() => [...document.querySelectorAll('[role=dialog] tbody input[type=checkbox]')].filter(b => b.checked).forEach(b => b.click())");
            var first = list.inWindow("tbody tr").first();
            first.locator("input[type=checkbox]").check();
            first.locator("textarea").fill("Automation plan " + list.stamp);
            return "Selected " + first.innerText().replaceAll("\\s+", " ").trim() + ", Remark Automation plan " + list.stamp;
        }, "Save", "the planned department", () -> list.windowRow("Planned"), r -> r.contains("Planned"));

        saveFlow("Change Refer Entity", () -> {
            String type = list.pick("re-t", "Consultant", "Refer Entity Type"), entity = list.pick("re-e", "", "Refer Entity");
            list.pressInWindow("Add");
            if (list.windowRow(entity).isEmpty()) list.problems.add("the refer entity was not added to the table");
            return "Refer Entity Type " + type + ", Refer Entity " + entity;
        }, "Save", "the refer entity", () -> list.windowRow("Consultant"), r -> !r.isEmpty());

        saveFlow("Assign Triage", () -> {
            String zone = list.pick("et-tri", "Ward - " + (Integer.parseInt(list.stamp) % 2 == 0 ? "Stable" : "Watch"), "Triage");
            list.enter("et-rsn", "Automation triage " + list.stamp, "Reason");
            triage = zone;
            return "Triage " + zone + ", Reason Automation triage " + list.stamp;
        }, "Save", "the current triage", () -> list.windowText().replaceAll("(?s).*Current Triage (.*?) Assign Triage.*", "$1"), t -> t.equals(triage));

        window("Activity Log", "The activities of the patient are listed, with the triage saved in this run", () -> list.windowRow("Automation triage " + list.stamp), r -> !r.isEmpty());

        saveFlow("Patient Task", list::fillTask, "Save", "the task", () -> list.windowRow("Automation task " + list.stamp), r -> !r.isEmpty() && !r.contains("Not saved"));

        saveFlow("Patient Status", () -> "Patient Status " + (status = list.pick("eps-st", Integer.parseInt(list.stamp) % 2 == 0 ? "^Recovering$" : "Received Medicine", "Patient Status")), "Save",
                "the status in Patient's Previous Status", () -> list.windowRow(USER), r -> r.contains(status));

        saveFlow("Admission Checklist", () -> {
            list.inWindow("input[type=checkbox]").first().setChecked(true);
            list.inWindow("input[type=text]").first().fill("Automation item " + list.stamp);
            list.enter("eac-n", "Automation checklist " + list.stamp, "Remark / Narration");
            return "First check list item selected with a remark, Remark / Narration Automation checklist " + list.stamp;
        }, "Save", "the selected item and the remark", () -> "Remark / Narration " + list.shown("eac-n", list.stamp) + ", first item " + (list.inWindow("input[type=checkbox]").first().isChecked() ? "selected" : "not selected"),
                s -> s.contains(list.stamp) && s.endsWith("item selected"));

        saveFlow("Company Approved Amount", list::fillApprovedAmount, "Save", "GL Reference No. GL" + list.stamp, () -> list.windowRow("GL" + list.stamp), r -> !r.isEmpty());

        changeAdmissionType();

        saveFlow("Medico Legal Case", list::fillLegalCase, "Save", "Docket No", () -> list.shown("mlc-dk", "DK"), d -> d.equals("DK" + list.stamp));


        action("Consent/Forms", () -> { if (opened("Consent/Forms")) fillAndSave("Consent/Forms", () -> "Form " + list.pick("elc-form", "AMBULATION|ACUTE PAIN", "Forms"), "Save"); });
        window("View Consent", "The consent forms of the patient can be searched", () -> list.searchConsents("evc-fd", "evc-td"), t -> t.matches(".*Consent/Forms List \\d+ Records?") && list.ok());
        newTab("Consent2", "The consent page of this site opens in a new tab", t -> t.url().startsWith(BASE));

        action("Attach Signature", () -> {
            list.attachSignature();
            result("Attach Signature - verify success toast message", "Click Attach Signature and select a picture; read the message shown", "A success message appears", list.saveSucceeded(), "Message shown: \"" + list.lastToast + "\"", "The signature was not saved.");
        });

        newTab("Print", "The Current Admitted Patient List report opens in a new tab", t -> t.url().contains("CurrentAdmittedPatientList"));
        newTab("Patient History", "The history of the patient opens in a new tab", t -> t.url().contains("patient-history"));
        action("Export To Excel", () -> {
            String file = list.download("Export To Excel");
            result("Export To Excel", "Click Export To Excel", "A file is downloaded", !file.isEmpty(), "Downloaded " + file, "No file was downloaded.");
        });

        otherScreen("View Details", "The registration details of the patient open", "/registration", MRN);
        otherScreen("Bed View", "The bed screen opens for the patient", "/ipd/graphical-view", MRN);
        otherScreen("UnReservation", "The UnReservation screen opens for the patient", "/ipd/unreservation", MRN);

        message("Patient Archive", "UUID Not Found", "This patient has no archive number (UUID), so there is no archive to open.");
        message("Referred Patients", "No referred patients", "This patient was not referred, so there is nothing to list.");
        message("Convert OPD Charges", "No Unbilled", "This patient has no unbilled outpatient charge to convert.");
        message("Convert OPD Prescription", "No Opd Prescription", "This patient has no outpatient prescription to convert.");
        message("Assign Bed", "already assigned", "The patient already has a bed, so no other bed can be assigned.");
        message("Cancel Admission", "Cancel not allowed", "The admission cannot be cancelled because it already has charges.");
        action("Confirm Admission", () -> manual("Confirm Admission", "Select the patient and look at Confirm Admission", "The button is available for an unconfirmed admission",
                list.enabled("Confirm Admission") ? "The button is available, although this admission is already confirmed. Please check it by hand." : "The button is disabled because this admission is already confirmed."));
        action("Additional Deposit Request", () -> manual("Additional Deposit Request", "Not clicked", "The deposit request is sent", "Not clicked: it sends an SMS to the mobile number of the patient, and the number of the test patient is made up. Please check it by hand with your own number."));

        closeAndRevoke();
        list.showPatient(DISCHARGE_MRN);
        fileFlow("Request MRD File", "Return MRD File");
        discharge();
        addSummary("Test patients", MRN + ", discharge: " + DISCHARGE_MRN);
        summary();
    }

    private String triage = "", status = "", admission = "";

    private void changeAdmissionType() {
        String button = "Change Admission Type";
        action(button, () -> {
            if (!opened(button)) return;
            boolean shown = !list.waitSelected("ecat-s", 10).isEmpty() && !list.waitSelected("ecat-doc", 10).isEmpty();
            result(button + " - Sub Dept and Doctor are shown", "Look at Sub Dept and Doctor in the open window", "The sub department and the doctor of the admission are filled in", shown,
                    "Sub Dept " + list.selected("ecat-s") + ", Doctor " + list.selected("ecat-doc"), "Sub Dept and Doctor are empty the first time the window is opened, and their lists have no values. They are filled only after the window is closed and opened again.");
            list.closeWindow();
            // the window reads the sub departments before it knows the department; the second time the lists are there
            saveFlow(button, () -> {
                list.waitSelected("ecat-doc", 10);
                admission = list.pick("ecat-t", list.selected("ecat-t").equals("Direct") ? "Elective" : "^Direct$", "Admission Type");
                if (list.waitSelected("ecat-doc", 8).isEmpty()) list.pick("ecat-doc", "", "Doctor");
                list.pressInWindow("Clear"); // the next of kin already saved is shown again as an unfinished entry
                return "Admission Type " + admission + ", Doctor " + list.selected("ecat-doc");
            }, "Update", "the admission type", () -> list.shown("ecat-t", admission), t -> t.equals(admission));
        });
    }

    /** Closes the admission and opens it again, so the patient can be used in the next run. */
    private void closeAndRevoke() {
        action("Close Admission", () -> {
            if (!opened("Close Admission") || !fillAndSave("Close Admission", () -> reason("close"), "Save")) return;
            list.closeWindow();
            page.waitForTimeout(2500);
            int n = list.openTab("Closed Admission");
            result("Close Admission - verify the admission is closed", "Click the Closed Admission tab and Search", "The patient is listed as closed", n == 1 && list.column("MRN").contains(MRN), "The patient is listed in Closed Admission", "The patient is not listed in Closed Admission.");
            if (!opened("Revoke Admission") || !fillAndSave("Revoke Admission", () -> reason("revoke"), "Save")) return;
            list.closeWindow();
            page.waitForTimeout(2500);
            n = list.openTab("Current Admitted List");
            boolean open = n == 1 && list.enabled("Close Admission");
            result("Revoke Admission - verify the admission is open again", "Click the Current Admitted List tab and Search", "The patient is admitted again", open, "The patient is listed again and Close Admission is available", "The admission is not open again.");
        });
    }

    /** Discharge opens its own screen: check list, details, Save. The app discharges only after Billing made the final bill. */
    private void discharge() {
        String button = "Discharge";
        action(button, () -> {
            String row = list.showPatient(DISCHARGE_MRN);
            if (!result(button + " - search the test patient", "Enter MRN " + DISCHARGE_MRN + " and click Search", "The admitted test patient is listed", !row.isEmpty(), row, "The test patient " + DISCHARGE_MRN + " is not in the list of admitted patients.")) return;
            String url = list.openScreen(button);
            if (!result(button + " - open the screen", "Select the patient and click Discharge", "The Discharge screen opens for the patient", url.contains("/ipd/discharge/new") && url.contains(DISCHARGE_MRN), "Opened " + list.heading() + " for MRN " + DISCHARGE_MRN, "The Discharge screen did not open.")) return;

            boolean open = list.pressOnScreen("Discharge Checklist");
            if (result(button + " - open the Discharge Checklist", "Click Discharge Checklist", "The Discharge Checklist window opens", open, "The window opened: " + list.windowTitle(), "The window did not open.")) {
                fillAndSave(button + " - Discharge Checklist", () -> {
                    var boxes = list.inWindow("input[type=checkbox]:visible");
                    for (int i = 1; i < 4; i++) boxes.nth(i).setChecked(true);
                    list.enter("dc-rem", "Automation discharge check list " + list.stamp, "Remark / Narration");
                    return "3 check list items selected, Remark Automation discharge check list " + list.stamp;
                }, "Save");
                list.closeWindow();
            }
            list.problems.clear();
            String details = "Type " + list.pick("de-type", "^HOME$", "Type") + ", Destination " + list.pick("de-dest", "^Home$", "Destination");
            list.enter("de-rem", "Automation discharge " + list.stamp, "Remarks");
            if (!result(button + " - enter the details", "Enter the details", "All details are entered", list.ok(), details + ", Remarks Automation discharge " + list.stamp, "Not all details could be entered.")) return;
            String said = list.saveOnScreen("Save");
            boolean bill = said.contains("final bill");
            step(list.toastPng != null ? list.toastPng : page.screenshot(), button + " - save", "Click Save and confirm with OK; read the message shown", "The patient is discharged",
                    bill ? "The details were accepted. The app discharges the patient only after Billing has made the final bill. Message shown: \"" + said + "\"" : said.isEmpty() ? "No message appeared." : "Message shown: \"" + said + "\"",
                    list.saveSucceeded() ? "PASS" : bill ? "MANUAL" : "FAIL");
            back(MRN);
        });
    }

    private String reason(String what) {
        list.enter("cr-rm", "Automation " + what + " " + list.stamp, "Remark");
        return "Remark Automation " + what + " " + list.stamp;
    }
}
