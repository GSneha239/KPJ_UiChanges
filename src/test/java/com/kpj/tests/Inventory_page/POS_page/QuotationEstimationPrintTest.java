package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.PurchaseUi;
import com.kpj.pages.Inventory_page.POS_page.QuotationEstimation;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Quotation Estimation (old Inventory &gt; POS; Billing &gt; Bill Estimation in the new UI): MRN search, bill template, Submit, find the
 * estimation in the list and Print it. Saves a REAL estimation. The other checks are in {@link QuotationEstimationTest}.
 */
public class QuotationEstimationPrintTest extends DevHisBase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public QuotationEstimationPrintTest() { super("Inventory_POS_QuotationEstimationPrint"); }

    public static void main(String[] args) {
        QuotationEstimationPrintTest t = new QuotationEstimationPrintTest();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private boolean check(String name, String action, String expected, boolean ok, String actual) {
        step(page, name, action, expected, actual == null || actual.isEmpty() ? "Nothing was shown" : actual, ok ? "PASS" : "FAIL");
        return ok;
    }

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
        meta("Quotation Estimation (Submit and Print)", "Inventory > Point Of Sale > Quotation Estimation",
                "&#9888; Saves a REAL estimation: MRN, bill template, Submit; then finds and prints it from the list.");
        String mrn = System.getProperty("mrn", "1100338867");
        String template = System.getProperty("qe.billTemplate", "ENDOSCOPY");
        String today = LocalDate.now().format(DAY);

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        QuotationEstimation qe = new QuotationEstimation(page);
        PurchaseUi ui = qe.ui;
        if (!check("Open Quotation Estimation", "Click Inventory -> Point Of Sale -> Quotation Estimation", "The list is shown", qe.openList(), page.url())) return;
        qe.search();
        int before = qe.rowsOf(mrn);
        if (!check("Click Add", "Click Add", "The form opens", qe.openAddForm(), page.url())) return;

        String name = qe.findPatient(mrn);
        if (!check("Enter MRN and click Find Patient", "Enter MRN " + mrn + ", Find Patient", "The patient's details are filled in", !name.isEmpty(),
                name.isEmpty() ? qe.lastMessage : name + ", payor " + ui.chosen("be-co") + ", class " + ui.chosen("be-class"))) return;
        String date = ui.value("#be-date");
        check("Date after the patient search", "Look at the Date", "It still shows today", date.equals(today), date.isEmpty() ? "The patient search emptied the Date" : date);
        if (!date.equals(today)) date = ui.pickDate("be-date", today);
        check("Pick the Date", "Pick today in the calendar", "The Date is today", date.equals(today), date);

        int charged = qe.serviceCount();     // today's pharmacy charges of the patient are listed by themselves
        String chosen = qe.chooseTemplate(template);
        check("Select Bill Template", "Select a Bill Template", "A template is selected", !chosen.isEmpty(), chosen);
        qe.addTemplate();
        int services = qe.serviceCount();
        if (!check("Click Add Bill Template", "Click Add Bill Template", "Its services are listed", services > charged, "Before " + charged + ", now " + services + " line(s)")) return;
        check("Total Bill Amount", "Compare the total with the services", "It is the sum of the services", Math.abs(qe.total() - qe.servicesTotal()) < 0.01,
                "Total " + qe.total() + ", services " + qe.servicesTotal());

        String early = qe.printForm();
        check("Print before saving", "Click Print", "A message asks to save first", early.toLowerCase().contains("save"), early);
        String toast = qe.submit();
        if (!check("Click Submit; verify success toast", "Click Submit", "The estimation is saved", PurchaseUi.isSuccess(toast), toast + " [" + ui.lastHttp + "]")) return;

        qe.openList();
        qe.search();
        int after = qe.rowsOf(mrn);
        if (!check("Find the estimation in the list", "Search today", "One more row for MRN " + mrn, after == before + 1, "Before " + before + ", now " + after)) if (after == 0) return;
        int tabs = page.context().pages().size();
        qe.rowButton(mrn, "Print").click();
        report("Click Print - the report opens in a new tab", "Click Print on the row", tabs, ui);
        addSummary("MRN", mrn);
        addSummary("Result", toast);
    }
}
