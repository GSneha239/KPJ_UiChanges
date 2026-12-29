package com.kpj.tests.Ip;

import com.kpj.pages.newui.BillEstimationPage;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Billing &gt; Bill Estimation on the new UI, from the user's recorded steps (2026-12-29): Add, Search Patient by Reg Date,
 * add a service, add a bill template, Submit, success message; then the estimation is looked up in the list.
 * Each run saves one estimation. Options: -Dbe.mrn, -Dbe.from, -Dbe.service, -Dbe.template.
 */
public class BillEstimationUiTest extends IpUiBase {

    private static final String MRN = System.getProperty("be.mrn", "1100338867");
    private static final String FROM = System.getProperty("be.from", "05/01/2026");
    private static final String SERVICE = System.getProperty("be.service", "mr");
    private static final String TEMPLATE = System.getProperty("be.template", "DELUXE PACKAGE");

    public BillEstimationUiTest() { super("Billing_BillEstimation", "Bill Estimation", "/billing/bill-estimation", "Billing"); }

    @Override
    protected String area() { return "Billing"; }

    private static String shown(String message) { return message.isEmpty() ? "No message" : message; }

    @Override
    protected void screen() {
        BillEstimationPage be = new BillEstimationPage(page);
        be.search();
        List<String> before = be.listed("/");        // every row has a date
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        be.add();
        check("Add", "Click Add", "The new estimation form opens", page.url().replaceAll("https?://[^/]+", ""), page.url().endsWith("/new"));
        String m = be.submit();
        check("Submit with nothing filled", "Click Submit on the empty form", "A message stops the save", shown(m), !m.isEmpty() && !m.toLowerCase().contains("success"));

        List<String> found = be.searchPatients(FROM, today);
        check("Search Patient by Reg Date", "Search Patient, Reg Date " + FROM + " to " + today + ", Search", "Patients are listed",
                "Reg Date " + be.regDate() + "; " + found.size() + " patient(s) shown", !found.isEmpty() && be.regDate().contains(FROM));
        if (!found.contains(MRN)) found = be.narrow(MRN);
        String mrn = found.contains(MRN) ? MRN : found.stream().filter(x -> be.rowText(x).matches("(?i).*(test|auto|\\bts ).*")).findFirst().orElse("");
        if (mrn.isEmpty()) {
            check("Pick the patient", "Pick MRN " + MRN, "A test patient is selected", "MRN " + MRN + " and no test-looking patient found: nothing saved", false);
            return;
        }
        be.pick(mrn);
        check("Pick the patient", "Select MRN " + mrn, "MRN and name fill in", "MRN " + be.mrn() + ", First Name " + be.firstName(), be.mrn().equals(mrn) && !be.firstName().isEmpty());

        String service = be.chooseService(SERVICE);
        be.addService();
        List<String> lines = be.services();
        check("Add a service", "Service Name \"" + SERVICE + "\", pick " + service + ", Add", "The service is in the list", lines.toString(),
                lines.size() == 1 && service.contains(lines.get(0).split(" ")[0]));

        String template = be.chooseTemplate(TEMPLATE);
        m = be.addTemplate();
        List<String> after = be.services();
        check("Add a bill template", "Bill Template " + template + ", Add Bill Template", "The template's services are added", (m.isEmpty() ? "" : m + "; ") + after, after.size() > lines.size());
        double sum = be.sum(), total = be.total();
        check("Total Bill Amount", "Add up the service lines", "The total equals the lines", String.format("Lines %.2f, Total Bill Amount %.2f", sum, total), sum > 0 && Math.abs(sum - total) < 0.01);

        m = be.submit();
        String low = m.toLowerCase();
        check("Submit - success message", "Click Submit", "\"Bill Estimation Saved Successfully\" is shown", shown(m), low.contains("saved successfully") && !low.contains("error"));

        be.backToList();
        be.search();
        List<String> rows = be.listed(mrn);
        String amount = String.format("%.2f", sum);
        long had = before.stream().filter(r -> r.contains(mrn) && r.replace(",", "").contains(amount)).count();
        long has = rows.stream().filter(r -> r.replace(",", "").contains(amount)).count();
        check("Verify it in the list", "Back, Search today's estimations", "One more row for MRN " + mrn + " with total " + amount,
                had + " -> " + has + " row(s) with that total; " + rows, sum > 0 && has == had + 1);
        addSummary("Estimation saved for", "MRN " + mrn + ", total " + amount);
    }
}
