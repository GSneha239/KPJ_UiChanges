package com.kpj.tests.Investigation_page.Lab_page.HistoPathology_page;

import com.google.gson.JsonObject;

import java.util.List;

/** Search the histology orders, upload a report file for one test, and check that the file is stored. */
public class HistoReportUpload extends HistoFlow {

    private com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page.HistoReportUpload upload;

    public HistoReportUpload() { super("Investigation_Lab_Histo Report Upload"); }

    public static void main(String[] args) {
        HistoReportUpload t = new HistoReportUpload();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Investigation - Lab - Histo Report Upload", "Investigation > Lab > Histopathology > Histo Report Upload",
                "Search the histology orders, upload a report file for one test, and check that the file is stored.");
        upload = new com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page.HistoReportUpload(page);
        if (!begin(upload)) return;
        upload.pickIn("ruSub", "Select", "Sub Group");
        asks("Search without a Sub Group", "Search", "Leave Sub Group empty and click Search", "A message asks for the sub group", "sub ?group");
        asks("Upload without a test", "Upload", "Click Upload with no test selected", "A message asks to select a test", "select");
        patientSteps("ruMrn");
        String filter = "";
        boolean answered = false;
        for (String where : List.of("Outsource", "In house")) { // the tests of outside laboratories first, then our own
            filter = upload.enterFilter(where);
            answered = upload.searchOrders();
            if (!upload.ownOrders().isEmpty()) break;
        }
        JsonObject order = searchStep(filter, answered, "Select the order and the test, Upload, enter the details, Save, verify the message and verify entered data is stored");
        if (order != null) { exports("CSV", "Excel", "PDF"); uploadOne(order); }
        summary();
    }

    private void uploadOne(JsonObject order) {
        upload.fresh();
        if (!orderStep(order)) return;
        boolean open = upload.selectTest() && upload.tap("Upload") && upload.windowOpens();
        if (!result("Open the Upload window", "Select the test in Test Details and click Upload", "The window Report Upload opens", open, "The window opened: " + upload.windowTitle(), "The window did not open.")) return;
        String entered = upload.fillUpload();
        if (!result("Enter the details", "Enter the date and time, attach the file and enter the note and the remarks", "All details are entered", upload.ok(), entered, "Not all details could be entered.")) return;
        if (!saveStep("Upload", "Save")) return;
        upload.closeWindow();
        boolean shown = upload.searchOrders() && upload.selectOrder(order) > 0 && upload.preview();
        upload.lastToast = "";
        result("Verify entered data is stored", "Search again, select the same order and click Preview", "The uploaded file is shown", shown, "Stored: the uploaded file opens in Report Preview", "The uploaded file is not shown, although the save showed a success message.");
    }
}
