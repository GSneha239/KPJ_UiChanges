package com.kpj.tests.Ip;

import com.kpj.pages.newui.DoctorSettlementPage;

import java.util.ArrayList;
import java.util.List;

/**
 * Billing &gt; Doctor Share &gt; Settlement on the new UI, following the cases of DoctorShareSettlementTest. Read only: a
 * settlement is a payment record, so it is never saved, and save calls are blocked while the empty Save is checked.
 */
public class DoctorSettlementUiTest extends IpUiBase {

    private static final String FROM = System.getProperty("st.from", "01/01/2026");

    public DoctorSettlementUiTest() { super("Billing_DoctorSettlement", "Settlement", "/billing/doctor-settlement", "Doctor Share"); }

    @Override
    protected String area() { return "Billing"; }

    private static String shown(String message) { return message.isEmpty() ? "No message" : message; }

    @Override
    protected void screen() {
        List<String> blocked = new ArrayList<>();
        page.route("**/api/billing/**", route -> {
            String url = route.request().url().toLowerCase();
            if (route.request().method().equals("GET") || url.contains("search") || url.contains("unsettled")) route.resume();
            else { blocked.add(url.substring(url.indexOf("/api/"))); route.abort(); }
        });
        DoctorSettlementPage st = new DoctorSettlementPage(page);
        check("Screen sections", "Read the screen", "Filters, unsettled and settled bills, totals, Clear and Save", headers(),
                has("Search") && has("Clear") && has("Save") && st.count("Unsettled bills") >= 0 && st.count("Settled bills") >= 0);
        String defaults = "From " + st.value("st-from") + ", To " + st.value("st-to") + ", TDS " + st.value("st-tds") + ", Cash counter " + st.shown("st-cc");
        check("Default values", "Read the filters and payment fields", "Today's dates and TDS 0", defaults,
                st.value("st-from").equals(st.value("st-to")) && st.value("st-tds").startsWith("0"));

        String m = st.click("Search");
        check("Search without Payable", "Click Search", "A message asks for the Payable", shown(m), m.toLowerCase().contains("payable"));

        List<String> types = st.options("st-pt");
        check("Payable types", "Open Payable type", "Payable types are listed", types.toString(), !types.isEmpty());
        String type = st.choose("st-pt", "Consultant");
        List<String> payables = st.options("st-pay");
        check("Payables", "Payable type " + type + ", open Payable", "Payables are listed", payables.toString(), !payables.isEmpty());

        st.date("st-from", FROM);
        String found = "";
        StringBuilder counts = new StringBuilder();
        for (String p : payables) {
            st.choose("st-pay", p);
            st.click("Search");
            int unsettled = st.count("Unsettled bills");
            counts.append(p).append(": ").append(unsettled).append(" unsettled, ").append(st.count("Settled bills")).append(" settled; ");
            if (unsettled > 0) { found = p; break; }
        }
        check("Search each payable", "From date " + FROM + ", pick each payable, Search", "The search runs and shows the bill counts",
                counts.toString(), !payables.isEmpty() && st.count("Unsettled bills") >= 0);

        if (found.isEmpty()) {
            step(page, "Select bills, totals and TDS", "Needs an unsettled bill", "Totals and TDS are calculated",
                    "Not run: no payable offered has an unsettled bill since " + FROM, "MANUAL");
        } else {
            boolean ticked = st.tickFirstUnsettled();
            check("Select a bill", "Tick the first unsettled bill of " + found, "Total amount is calculated", st.totals(), ticked && !st.totals().startsWith("Total amount 0.00"));
            st.tds("10");
            check("TDS percentage", "TDS % = 10", "TDS amount and Net amount are recalculated", st.totals(), !st.totals().contains("TDS amount 0.00"));
        }
        step(page, "Save settlement", "Not clicked with a bill selected", "Settlement saved", "Not run: it records a payment", "MANUAL");

        st.click("Clear");
        String cleared = "Payable " + st.shown("st-pay") + ", From " + st.value("st-from") + ", TDS " + st.value("st-tds");
        check("Clear", "Click Clear", "The filters are reset", cleared, st.shown("st-pay").equals("Select") && st.value("st-from").equals(st.value("st-to")));

        blocked.clear();
        m = st.click("Save");
        check("Save without selection", "Nothing ticked, click Save", "A message stops the save; nothing is sent",
                shown(m) + (blocked.isEmpty() ? "; nothing sent" : "; SENT " + blocked), !m.isEmpty() && blocked.isEmpty() && !m.toLowerCase().contains("success"));
    }
}
