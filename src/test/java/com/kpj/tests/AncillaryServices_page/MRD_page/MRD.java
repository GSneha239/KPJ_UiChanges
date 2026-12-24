package com.kpj.tests.AncillaryServices_page.MRD_page;

import com.kpj.tests.ModuleFlow;

import java.util.List;

/** Ancillary Services &gt; MRD &gt; MRD: allocates a file, adds a CPT code, a deficiency and a note, and finds the file in the list. */
public class MRD extends ModuleFlow {

    /** A test patient registered by our own Emergency Registration test; -Dmrn= uses another one. */
    private static final String MRN = System.getProperty("mrn", "ED000469");

    public MRD() { super("AncillaryServices_MRD_MRD"); }

    public static void main(String[] args) { MRD t = new MRD(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Ancillary Services - MRD - MRD", "Ancillary Services > MRD > MRD",
                "Every tab and button of the MRD screen for a test patient: allocation and its update, CPT code, deficiency, note, file status, request, transfer, return, the buttons below the list, and archive. Every run saves a new file and archives it at the end.");
        signIn();
        com.kpj.pages.AncillaryServices_page.MRD_page.MRD mrd = new com.kpj.pages.AncillaryServices_page.MRD_page.MRD(page);
        if (!open(mrd) || !add(mrd)) return;

        if (!check(mrd, "Search the patient", "Click All, enter MRN " + MRN + " and click Find", "The patient details are shown", mrd.findPatient(MRN), "Patient " + MRN + " is shown", "The patient was not found.")) return;

        String details = mrd.fillAllocation();
        if (!check(mrd, "Enter the allocation details", "Click Allocation and enter the storage details", "All details are entered", mrd.ok(), details, "The details could not be entered.")) return;
        mrd.savePopup();
        if (!saved(mrd, "Verify success toast message", "Click Save; read the message shown")) return;
        String row = mrd.rowInTab("Allocated", mrd.tag);
        boolean all = check(mrd, "Verify the file is in the Allocated table", "Look for Classification Tag " + mrd.tag, "The allocated file is listed", !row.isEmpty(), "Found in the table: " + row, "The file was not found in the table.");

        mrd.saveCptCode();
        if (saved(mrd, "Add a CPT code", "Select the file, click CPT Code, select a code, click Add and Save; read the message shown")) {
            row = mrd.rowInTab("CPT Code", mrd.stamp);
            all &= check(mrd, "Verify the CPT code is stored in the table", "Look for \"Other " + mrd.stamp + "\" in the CPT Code tab", "The CPT code is listed", !row.isEmpty(), "Found in the table: " + row, "The CPT code was not found in the table.");
        } else all = false;

        mrd.saveDeficiency();
        if (saved(mrd, "Add a deficiency", "Select the file, click Deficiency Check List, select an item, enter a remark and Save; read the message shown")) {
            row = mrd.rowInTab("Deficiency Check List", mrd.stamp);
            all &= check(mrd, "Verify the deficiency is stored in the table", "Look for \"Deficiency " + mrd.stamp + "\"", "The deficiency is listed", !row.isEmpty(), "Found in the table: " + row, "The deficiency was not found in the table.");
        } else all = false;

        mrd.saveNote();
        if (saved(mrd, "Add a note", "Open the Note tab, enter a note and click Add; read the message shown")) {
            row = mrd.rowInTab("Note", mrd.stamp);
            all &= check(mrd, "Verify the note is stored in the table", "Look for \"Note " + mrd.stamp + "\"", "The note is listed", !row.isEmpty(), "Found in the table: " + row, "The note was not found in the table.");
        } else all = false;

        mrd.updateAllocation();
        if (saved(mrd, "Update the allocation", "Select the file, click View, change the Classification Tag and click Update; read the message shown")) {
            row = mrd.rowInTab("Allocated", mrd.tag + " updated");
            all &= check(mrd, "Verify the update is stored in the table", "Look for Classification Tag \"" + mrd.tag + " updated\" in the Allocated tab", "The new tag is listed", !row.isEmpty(), "Found in the table: " + row, "The new tag was not found in the table.");
        } else all = false;
        String log = mrd.storageLog();
        all &= check(mrd, "Open the storage log", "Click Log on the file in the Allocated tab", "The storage changes of the file are listed", !log.isEmpty() && !log.contains("No Records"), log, "The log is not shown. " + log);
        mrd.closeWindow();

        String status = mrd.fileStatus();
        all &= check(mrd, "Open the File Status tab", "Select the file and open the File Status tab", "The storage place and the status of the file are shown", status.contains("Status: Allocated"), status, "The status is not shown. " + status);

        all &= movement(mrd, "Requested", "Request") & movement(mrd, "Transferred", "Transfer") & movement(mrd, "Return", "Return");

        List<String> rows = mrd.searchList(MRN);
        boolean listed = mrd.ok() && rows.stream().anyMatch(r -> r.contains(MRN));
        all &= check(mrd, "Verify entered data is stored in the table", "Go back to the list, select Select Date, enter 1 year (" + mrd.lastDates + "), MRN " + MRN + " and Classification Tag " + mrd.tag + " and click Search", "The file is listed", listed,
                "Found in the table: " + (rows.isEmpty() ? "" : rows.get(0)), "The file was not found in the list.");
        if (listed) all &= listButtons(mrd);
        all &= archive(mrd);
        addSummary("Patient / Classification Tag", MRN + " / " + mrd.tag);
        if (all) addSummary("Result", "Saved and found in the table");
    }

    /** A tab of the file movement and the button that fills it. */
    private boolean movement(com.kpj.pages.AncillaryServices_page.MRD_page.MRD mrd, String tab, String button) {
        List<String> headings = mrd.tabHeadings(tab);
        boolean shown = check(mrd, "Open the " + tab + " tab", "Click the " + tab + " tab", "The tab opens with its table", headings.contains("File No."), "Columns: " + String.join(", ", headings), "The table is not shown.");
        boolean open = mrd.openMovement(button);
        boolean noRight = !open && mrd.refusedForRights();
        String reason = noRight
                ? "Not tested: the login " + USER + " does not have permission to " + button.toLowerCase() + " files. Message shown: \"" + mrd.lastToast + "\"."
                : "The " + button + " window did not open. " + String.join("; ", mrd.problems);
        step(page, button + " the file", "Select the file and click " + button, "The " + button + " window opens", open ? "The window opened. Saving it is not checked by this script yet." : reason, open || noRight ? "MANUAL" : "FAIL");
        if (noRight) addSummary(button, "Not tested, login " + USER + " has no permission");
        mrd.closeWindow();
        return shown && (open || noRight);
    }

    /** The buttons below the list, each for the file selected in the list. */
    private boolean listButtons(com.kpj.pages.AncillaryServices_page.MRD_page.MRD mrd) {
        boolean all = true;
        if (check(mrd, "Open Medico Legal Case", "Select the file and click Medico Legal Case", "The Medico Legal Case window opens", mrd.openFromList(MRN, "Medico Legal Case"), "The window opened", "The window did not open.")) {
            String docket = "DK" + mrd.stamp;
            mrd.saveMedicoLegalCase();
            if (saved(mrd, "Save the Medico Legal Case", "Enter Police Station, Docket No " + docket + ", Date and Remark, attach a document, select a check list item and click Save; read the message shown")) {
                String stored = mrd.openFromList(MRN, "Medico Legal Case") ? mrd.docketNo() : "";
                all &= check(mrd, "Verify the Medico Legal Case is stored", "Open Medico Legal Case again", "The Docket No entered is shown", docket.equals(stored), "Docket No " + stored, "The Docket No shown is \"" + stored + "\" instead of \"" + docket + "\".");
            } else all = false;
        } else all = false;

        boolean history = mrd.openFromList(MRN, "Patient Record History"), noArchive = mrd.lastToast.contains("UUID");
        step(page, "Open Patient Record History", "Select the file and click Patient Record History", "The record history of the patient opens",
                history ? "The window opened"
                        : noArchive ? "This test patient has no archive number (UUID), so there is no history to open. Message shown: \"" + mrd.lastToast + "\". Please check this button by hand with a patient that has one."
                        : "The history did not open. " + (mrd.lastToast.isEmpty() ? "No message was shown." : "Message shown: \"" + mrd.lastToast + "\""), history ? "PASS" : noArchive ? "MANUAL" : "FAIL");
        all &= history || noArchive;

        List<String> rows = mrd.openFromList(MRN, "MRD Non Allocated List") ? mrd.allNonAllocated() : List.of();
        all &= check(mrd, "Open MRD Non Allocated List", "Click MRD Non Allocated List and clear the MRN filter", "Patients without a file are listed", !rows.isEmpty(), "First patient: " + first(rows), "No patient is listed.");

        rows = mrd.openFromList(MRN, "File Movement History") ? mrd.windowRows() : List.of();
        boolean moved = rows.stream().anyMatch(r -> r.contains(MRN) && r.contains("Allocated"));
        all &= check(mrd, "Open File Movement History", "Select the file and click File Movement History", "The movements of the patient's files are listed", moved, rows.size() + " movement(s). Latest: " + first(rows), "The allocation is not listed.");

        boolean investigation = mrd.openFromList(MRN, "Investigation View") && mrd.windowText().contains("Pathology") && mrd.windowText().contains("Radiology");
        all &= check(mrd, "Open Investigation View", "Select the file and click Investigation View", "The Pathology and Radiology orders of the patient are shown", investigation, "Pathology and Radiology are shown", "The orders are not shown.");

        String dates = mrd.openFromList(MRN, "Pending File Return List") ? mrd.pendingReturns() : "";
        all &= check(mrd, "Open Pending File Return List", "Click Pending File Return List, select Select Date and enter a 1 year range", "The list opens and accepts the dates", mrd.ok() && !dates.isEmpty(), dates + ". " + (mrd.windowText().contains("No Records Found") ? "No file is waiting to be returned" : "Files are listed"), "The list could not be used.");
        mrd.closeWindow();
        return all;
    }

    /** Archives the file this run created. */
    private boolean archive(com.kpj.pages.AncillaryServices_page.MRD_page.MRD mrd) {
        if (!add(mrd, "Click Add to open the file again") || !check(mrd, "Search the patient again", "Click All, enter MRN " + MRN + " and click Find", "The patient details are shown", mrd.findPatient(MRN), "Patient " + MRN + " is shown", "The patient was not found.")) return false;
        mrd.archive();
        if (!saved(mrd, "Archive the file", "Select the file of this run, click Archive, answer Yes, select a reason, enter a remark and click OK; read the message shown")) return false;
        String row = mrd.rowInTab("Archive", mrd.stamp);
        return check(mrd, "Verify the file is in the Archive table", "Look for \"Archive " + mrd.stamp + "\" in the Archive tab", "The archived file is listed", !row.isEmpty(), "Found in the table: " + row, "The file was not found in the Archive tab.");
    }

    private static String first(List<String> rows) { return rows.isEmpty() ? "(none)" : rows.get(0); }
}
