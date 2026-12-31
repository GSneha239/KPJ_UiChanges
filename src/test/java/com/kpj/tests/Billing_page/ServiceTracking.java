package com.kpj.tests.Billing_page;

import com.google.gson.JsonObject;
import com.kpj.tests.BillingFlow;

import java.util.List;

import static com.kpj.pages.Billing_page.BillingPageScreen.of;

/**
 * Billing &gt; Service Tracking of the redesigned nHIS UI (menu entry "Service Consumption"): every patient type and status, the patient
 * searches, all filters, the messages and Clear. Nothing is saved: accepting, starting and completing a service needs a listed service.
 */
public class ServiceTracking extends BillingFlow {

    private com.kpj.pages.Billing_page.ServiceTracking st;
    private int listed;

    public ServiceTracking() { super("Billing_Service tracking"); }

    public static void main(String[] args) {
        ServiceTracking t = new ServiceTracking();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Billing - Service tracking", "Billing > Service Consumption (Service tracking)", "Search the billed services in every way, use every filter and check the messages and Clear. Nothing is saved.");
        st = new com.kpj.pages.Billing_page.ServiceTracking(page);
        if (!start(st)) return;
        st.guardSaves("service-consumption", "grid|setup");
        action("messages", () -> {
            refused("Save", "Save without a service", "Click Save with no service selected", "A message asks to select a service", "The empty list is sent to be saved.");
            List<JsonObject> list = st.services();
            boolean said = !st.lastToast.isEmpty() && !st.lastToast.equalsIgnoreCase("Error");
            result("Search without dates", "Leave both dates empty and click Search", "Services are listed, or a message is shown", !list.isEmpty() || said, list.isEmpty() ? "Message shown: \"" + st.lastToast + "\"" : list.size() + " service(s)", st.lastToast.isEmpty() ? "Nothing is listed and no message is shown." : "Only \"" + st.lastToast + "\" is shown.");
        });
        for (String type : List.of("OPD", "IPD")) for (String status : List.of("Pending", "Completed", "ALL")) action("search", () -> search(type, status));
        action("patient", () -> {
            st.tap("OPD");
            patientSteps("sc-mrn", OUTPATIENT);
            st.lastYear("sc-from", "sc-to");
            st.tap("ALL");
            List<JsonObject> mine = st.services();
            result("Search by MRN", "Click Search", "Only the services of this patient are listed, or a message says that there are none", st.ok() && !st.request.contains("\"patientId\":0") && (mine.isEmpty() ? st.lastToast.toLowerCase().contains("no record") : mine.stream().allMatch(s -> of(s, "mrno").equals(OUTPATIENT))), mine.isEmpty() ? "Message shown: \"" + st.lastToast + "\"" : mine.size() + " service(s) of " + OUTPATIENT, "The patient was not used in the search.");
        });
        filter("Group", "sc-grp", "Bed", "groupId", "Sub group", "sc-sub", "subGroupId");
        filter("Department", "sc-dep", "ACCIDENT & EMERGENCY", "departmentId", "Sub department", "sc-sdep", "subDepartmentId");
        filter("Health plan", "sc-hp", "", "healthPlanId", "", "", "");
        filter("Employee", "sc-emp", "", "employeeId", "", "", "");
        action("clear", () -> {
            st.tap("Clear");
            page.waitForTimeout(1000);
            result("Clear", "Click Clear", "The filters and the list are empty", st.value("sc-mrn").isEmpty() && st.chosen("sc-emp").equalsIgnoreCase("Select") && st.rows().isEmpty(), "MRN, Employee and the list are empty", "The MRN box shows \"" + st.value("sc-mrn") + "\" and Employee shows \"" + st.chosen("sc-emp") + "\".");
        });
        manual("Accept, start and complete a service", "Select a listed service, enter the employee, the doctor and a remark and click Save", "A success message appears and the service is stored with its new status",
                listed == 0 ? "Not tested: no service is listed in the last year, for OPD and for IPD. It needs a billed service that is set up for tracking." : "Not tested: " + listed + " service(s) are listed, but they belong to other patients.");
        summary();
    }

    private void search(String type, String status) {
        String dates = st.lastYear("sc-from", "sc-to");
        st.tap(type);
        st.tap(status);
        List<JsonObject> list = st.services();
        listed += list.size();
        boolean ok = st.ok() && (list.isEmpty() ? st.lastToast.toLowerCase().contains("no record") : st.number("Services (\\d+)") == list.size());
        result("Search " + type + " - " + status, "Enter a date range of 1 year, select " + type + " and " + status + " and click Search", "The services are listed, or a message says that there are none", ok, dates + ". " + (list.isEmpty() ? "Message shown: \"" + st.lastToast + "\"" : list.size() + " service(s). First: " + first(st.rows())), list.isEmpty() ? "The list is empty and no message is shown." : "The number of services on the screen is different.");
    }

    /** Uses one filter, or a filter with the one that depends on it. */
    private void filter(String name, String id, String text, String key, String name2, String id2, String key2) {
        action(name, () -> {
            st.tap("Clear");
            st.lastYear("sc-from", "sc-to");
            st.tap("ALL");
            st.fresh();
            String chosen = st.option(id, text, name);
            if (!name2.isEmpty()) { page.waitForTimeout(1200); chosen += ", " + st.option(id2, "", name2); }
            boolean ok = st.ok();
            int n = st.services().size();
            result("Filter by " + name + (name2.isEmpty() ? "" : " and " + name2), "Select a value and click Search", "The search uses the filter", ok && !st.request.isEmpty() && !st.request.contains("\"" + key + "\":0") && (key2.isEmpty() || !st.request.contains("\"" + key2 + "\":0")), chosen + ": " + n + " service(s)", "The filter was not used in the search.");
        });
    }
}
