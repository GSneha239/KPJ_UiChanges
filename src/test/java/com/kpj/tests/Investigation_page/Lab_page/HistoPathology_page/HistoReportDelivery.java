package com.kpj.tests.Investigation_page.Lab_page.HistoPathology_page;

import com.google.gson.JsonObject;

/** Search the finished histology reports of the last 15 days, deliver one, and check that the delivery is stored. */
public class HistoReportDelivery extends HistoFlow {

    private com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page.HistoReportDelivery delivery;

    public HistoReportDelivery() { super("Investigation_Lab_Histo Report Delivery"); }

    public static void main(String[] args) {
        HistoReportDelivery t = new HistoReportDelivery();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Investigation - Lab - Histo Report Delivery", "Investigation > Lab > Histopathology > Histo Report Delivery",
                "Search the finished histology reports of the last 15 days, deliver one, and check that the delivery is stored.");
        delivery = new com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page.HistoReportDelivery(page);
        if (!begin(delivery)) return;
        delivery.pickIn("rdSg", "Select", "Sub Group");
        asks("Search without a Sub Group", "Search", "Leave Sub Group empty and click Search", "A message asks for the sub group", "sub ?group");
        asks("Delivered without a test", "Delivered", "Click Delivered with no test selected", "A message asks to select a test", "select");
        patientSteps("rdMrn");
        String filter = delivery.enterFilter("Not Delivered");
        boolean answered = delivery.searchOrders();
        if (answered && !delivery.tests.isEmpty()) delivery.openOrders();
        JsonObject order = searchStep(filter, answered, "Select the order and the test, Delivered, Save, verify the message and verify entered data is stored");
        if (order != null) { exports("CSV", "Excel", "PDF"); deliver(order); }
        summary();
    }

    private void deliver(JsonObject order) {
        delivery.fresh();
        if (!orderStep(order)) return;
        String test = delivery.val(delivery.tests.get(0), "orderdetailid");
        boolean open = delivery.selectTest() && delivery.tap("Delivered") && delivery.windowOpens();
        if (!result("Open the Delivered window", "Select the test in Test Details and click Delivered", "The window Report DeliveredBY opens", open, "The window opened: " + delivery.windowTitle(), "The window did not open.")) return;
        String by = delivery.deliveredBy();
        if (!result("Enter the details", "Look at Delivered By; the screen fills it in and it cannot be changed", "Delivered By is filled in", delivery.ok(), "Delivered By " + by, "The window is not filled in.")) return;
        if (!saveStep("Delivered", "Save")) return;
        delivery.closeWindow();
        delivery.enterFilter("Delivered");
        boolean listed = delivery.searchOrders() && delivery.tests.stream().anyMatch(t -> delivery.val(t, "orderdetailid").equals(test));
        delivery.lastToast = "";
        result("Verify entered data is stored", "Select Delivered, click Search and look for the same test", "The test is listed as delivered", listed, "Stored: the test of " + delivery.describe(order) + " is listed as delivered", "The test is not listed as delivered, although the save showed a success message.");
    }
}
