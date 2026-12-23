package com.kpj.tests.Inventory_page.POS_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.PurchaseUi;
import com.kpj.pages.Inventory_page.POS_page.QuotationEstimation;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Quotation Estimation (old Inventory &gt; POS; Billing &gt; Bill Estimation in the new UI): the form's checks, removing a service, Cancel,
 * an External Patient estimation and the list's buttons. Saves a REAL estimation; the MRN flow is in {@link QuotationEstimationPrintTest}.
 */
public class QuotationEstimationTest extends DevHisBase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public QuotationEstimationTest() { super("Inventory_POS_QuotationEstimation"); }

    public static void main(String[] args) {
        QuotationEstimationTest t = new QuotationEstimationTest();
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
        meta("Quotation Estimation", "Inventory > Point Of Sale > Quotation Estimation",
                "&#9888; Saves a REAL estimation for an External Patient, and checks the form and the list.");
        String mrn = System.getProperty("mrn", "1100338867");
        String template = System.getProperty("qe.billTemplate", "ENDOSCOPY");
        LocalDate today = LocalDate.now();

        new com.kpj.pages.newui.NewUi(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        QuotationEstimation qe = new QuotationEstimation(page);
        PurchaseUi ui = qe.ui;
        if (!check("Open Quotation Estimation", "Click Inventory -> Point Of Sale -> Quotation Estimation", "The list is shown", qe.openList(), page.url())) return;
        if (!check("Click Add", "Click Add", "The form opens", qe.openAddForm(), page.url())) return;

        String empty = qe.submit();
        check("Submit an empty form", "Click Submit", "A message asks for the MRN", empty.toLowerCase().contains("mrn"), empty);
        qe.findPatient("999999999999");
        check("MRN that does not exist", "Enter MRN 999999999999, Find Patient", "A message says it is not found", !qe.lastMessage.isEmpty(), qe.lastMessage);
        String name = qe.findPatient(mrn);
        check("Enter MRN and click Find Patient", "Enter MRN " + mrn + ", Find Patient", "The patient is filled in", !name.isEmpty(), name.isEmpty() ? qe.lastMessage : name);
        int charged = qe.serviceCount();     // today's pharmacy charges of the patient are listed by themselves
        String noTemplate = qe.addTemplate();
        check("Add Bill Template without choosing one", "Click Add Bill Template", "A message asks for the template", noTemplate.toLowerCase().contains("template"), noTemplate);

        qe.chooseTemplate(template);
        qe.addTemplate();
        int services = qe.serviceCount();
        if (check("Add Bill Template", "Choose a template, Add Bill Template", "Its services are listed", services > charged, "Before " + charged + ", now " + services + " line(s)")) {
            double total = qe.total(), first = qe.serviceAmount(0);
            qe.removeService(0);
            check("Delete a service", "Click Delete on the first service", "It is removed and the total goes down by " + first,
                    qe.serviceCount() == services - 1 && Math.abs(qe.total() - (total - first)) < 0.01, "Services " + services + " to " + qe.serviceCount() + ", total " + total + " to " + qe.total());
        }
        String left = qe.cancel();
        check("[Button] Cancel", "Click Cancel", "The form is emptied", left.isEmpty() && qe.serviceCount() == 0, "Left: \"" + left + "\", " + qe.serviceCount() + " service(s)");
        check("[Button] Back", "Click Back", "The list is shown", qe.back(), page.url());

        // ---- External Patient
        qe.openAddForm();
        String store = System.getProperty("qe.store", "Pharmacy Main Store");
        String visitor = "AUTOEXT" + String.valueOf(System.currentTimeMillis()).substring(7);
        String form = qe.fillExternal(visitor, today.format(DAY), store);
        check("[External Patient] Fill the form", "Name, mobile, age, gender, store, payor, pricing policy, class", "All are entered", !form.isEmpty(), qe.lastForm);

        // ---- one item at a time
        String item = System.getProperty("qe.item", "Panadol"), code = System.getProperty("qe.code", "PH10000000");
        if (check("[Item] Pick by Name", "Type " + item + " in Name, pick " + code, "Its Code is filled in", qe.pickItem(item, code), ui.value("#be-icode") + " " + ui.value("#be-iname"))) {
            java.util.List<String> batches = qe.openBatches();
            if (check("[Item] Open the Batch List", "Enter in Code", "Batches are listed", !batches.isEmpty(), batches.size() + " batch(es)")) {
                check("[Item] Batch List details", "Look at the batches", "Item name, batch code, expiry date and a price", batches.get(0).matches("[^|]*\\w[^|]*\\| *[^| ][^|]*\\| *[^| ][^|]*\\| *(?!0(\\.0+)? *\\|)[\\d.,]+ *\\|.*"),
                        "Name | Batch | Expiry | MRP | Factor | Quantity: " + String.join("  //  ", batches));
                check("[Item] Choose a batch", "Click the first batch", "The list closes", qe.chooseBatch(), "Unit Price " + ui.value("#be-mrp"));
                if (check("[Item] Add it", "Quantity 2, Enter", "The item is listed", qe.addItem("2") == 1, qe.serviceCount() + " line(s)")) {
                    qe.unitPrice(0, "1.50");
                    check("[Item] Change the Unit Price", "Unit Price 1.50 on the line", "The total is 3.00", Math.abs(qe.total() - 3) < 0.01, "Total " + qe.total());
                    qe.removeService(0);
                    check("[Item] Delete it", "Click Delete", "Nothing is left and the total is 0", qe.serviceCount() == 0 && qe.total() == 0, qe.serviceCount() + " line(s), total " + qe.total());
                    if (qe.addItem("2") > 0) qe.unitPrice(0, "1.50");              // the item stays chosen: the quotation is saved with it
                }
            }
        }
        int items = qe.serviceCount();
        qe.chooseTemplate(template);
        qe.addTemplate();
        check("[External Patient] Add Bill Template", "Choose a template, Add Bill Template", "Its services are listed", qe.serviceCount() > items, "Before " + items + ", now " + qe.serviceCount() + " line(s)");
        String toast = qe.submit();
        boolean saved = check("[External Patient] Click Submit", "Click Submit", "The estimation is saved", PurchaseUi.isSuccess(toast), toast + " [" + ui.lastHttp + "]");

        // ---- nothing to quote
        qe.openList();
        boolean opened = qe.openAddForm();
        String bare = opened ? qe.fillExternal("AUTOEMPTY" + System.currentTimeMillis() % 100000, today.format(DAY), store) : "";
        if (check("[External Patient] Fill the form again, no items", "Add, patient details only", "All are entered", !bare.isEmpty(), opened ? bare.isEmpty() ? qe.lastForm : bare : "The form did not open")) {
            String nothing = qe.submit();
            check("[External Patient] Submit without items", "Click Submit", "A message asks for items or services", !nothing.isEmpty() && !PurchaseUi.isSuccess(nothing), nothing + " [" + ui.lastHttp + "]");
        } else step(page, "[External Patient] Submit without items", "Click Submit", "A message asks for items or services", "Not tried: the patient form could not be filled", "SKIPPED");

        // ---- list
        qe.openList();
        ui.pickDate("be-from", today.minusMonths(2).format(DAY));
        int rows = qe.search();
        check("[List] Search", "From Date 2 months back, Search", "Estimations are listed", rows > 0, rows + " row(s), server answered " + ui.searchStatus);
        if (saved) check("[External Patient] Find it in the list", "Search", visitor + " is listed", qe.rowsOf(visitor) > 0, qe.rowsOf(visitor) > 0 ? qe.rowText(visitor) : "Not listed");
        if (qe.rowsOf(mrn) > 0) {
            qe.filterList(mrn);
            check("[List] Search box", "Type " + mrn, "Only this patient's rows are left", qe.rowsOf(mrn) > 0 && qe.rowsOf(mrn) == qe.serviceCount(), qe.serviceCount() + " row(s)");
            String document = qe.attachment(mrn);
            check("[List] Attachment", "Click Attachment on the row", "The document dialog opens", !document.isEmpty(), document);
            qe.filterList("");
        }
        for (String b : new String[]{"Copy", "CSV", "Excel", "PDF", "Print"}) {
            String did = ui.reaction(ui.action(b));
            check("[List] " + b, "Click " + b, "The list is copied, downloaded or printed", !did.isEmpty(), did);
        }
        addSummary("Result", toast);
    }
}
