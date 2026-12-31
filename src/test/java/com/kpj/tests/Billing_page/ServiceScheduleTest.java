package com.kpj.tests.Billing_page;

import com.google.gson.JsonObject;
import com.kpj.pages.Billing_page.ServiceSchedulePage;
import com.kpj.tests.BillingFlow;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.kpj.pages.Billing_page.BillingPageScreen.of;

/**
 * Billing &gt; Service Schedule of the redesigned nHIS UI: every patient type and status, the patient searches, the filters, the schedule of a
 * service, Save and Clear. SAVES on every run: the first listed service gets a schedule date and a remark.
 */
public class ServiceScheduleTest extends BillingFlow {

    private ServiceSchedulePage ss;
    /** The services of each search, by "OPD Pending" and so on. */
    private final Map<String, List<JsonObject>> found = new LinkedHashMap<>();

    public ServiceScheduleTest() { super("Billing_Service schedule"); }

    public static void main(String[] args) {
        ServiceScheduleTest t = new ServiceScheduleTest();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Billing - Service schedule", "Billing > Service Schedule", "Search the services in every way, plan the date of one service with a remark, save it and check that it is stored; check the messages and Clear.");
        ss = new ServiceSchedulePage(page);
        if (!start(ss)) return;
        ss.guardSaves("service-schedule", "fetch|setup");
        action("first view", () -> {
            result("Values when the page opens", "Look at the filters", "Both dates show today", !ss.value("ss-from").isEmpty() && ss.value("ss-from").equals(ss.value("ss-to")), "From date and To date " + ss.value("ss-from") + ", OPD, Pending", "From date shows \"" + ss.value("ss-from") + "\" and To date shows \"" + ss.value("ss-to") + "\".");
            refused("Save", "Save without a service", "Click Save with no service selected", "A message asks to select a service", "The empty schedule is sent to be saved.");
        });
        for (String type : List.of("OPD", "IPD")) for (String status : List.of("Pending", "Completed", "Both")) action("search", () -> search(type, status));
        String type = found.getOrDefault("OPD Both", List.of()).isEmpty() ? "IPD" : "OPD";
        List<JsonObject> all = found.getOrDefault(type + " Both", List.of());
        String mrn = all.isEmpty() ? OUTPATIENT : of(all.get(0), "mrno");
        action("patient", () -> {
            ss.tap("OPD"); // Patient Search only finds patients of the selected type, and only selects one with an open visit
            patientSteps("ss-mrn", OUTPATIENT);
            ss.tap(type);
            page.locator("#ss-mrn").fill(mrn);
            ss.tapAndWait("Find patient", 2500);
            ss.lastYear("ss-from", "ss-to");
            ss.tap("Both");
            List<JsonObject> mine = ss.services();
            result("Search by MRN", "Enter MRN " + mrn + ", click Find patient and then Search", "Only the services of this patient are listed", (all.isEmpty() || !mine.isEmpty()) && mine.stream().allMatch(s -> of(s, "mrno").equals(mrn)), mine.size() + " service(s) of " + mrn, "Services of other patients are listed, or none.");
        });
        action("filters", () -> filters(all.size()));
        if (all.isEmpty()) manual("Plan a service", "Select a service, enter the schedule date and click Save", "A success message appears and the date is stored", "Not tested: no service was found in the last year.");
        else action("plan", () -> plan(type));
        action("clear", () -> {
            ss.tap("Clear");
            page.waitForTimeout(1000);
            result("Clear", "Click Clear", "The filters and both lists are empty", ss.value("ss-mrn").isEmpty() && ss.rows().isEmpty(), "The MRN and both lists are empty", "The MRN box shows \"" + ss.value("ss-mrn") + "\" and " + ss.rows().size() + " record(s) are still listed.");
        });
        summary();
    }

    private void search(String type, String status) {
        String dates = ss.lastYear("ss-from", "ss-to");
        ss.tap(type);
        ss.tap(status);
        List<JsonObject> list = ss.services();
        found.put(type + " " + status, list);
        boolean ok = ss.ok() && ss.number("Services (\\d+)") == list.size();
        String good = list.isEmpty() ? "Message shown: \"" + ss.lastToast + "\"" : list.size() + " service(s). First: " + first(ss.rows()), bad = "The number of services on the screen is different.";
        if (list.isEmpty()) { ok &= ss.lastToast.toLowerCase().contains("no record"); bad = "The list is empty and no message is shown."; }
        if (status.equals("Both")) {
            int sum = found.getOrDefault(type + " Pending", List.of()).size() + found.getOrDefault(type + " Completed", List.of()).size();
            if (list.size() != sum) { ok = false; bad = "Both lists " + list.size() + " services, but Pending and Completed together list " + sum + "."; }
        }
        result("Search " + type + " - " + status, "Enter a date range of 1 year, select " + type + " and " + status + " and click Search", "The services are listed, or a message says that there are none", ok, dates + ". " + good, bad);
    }

    private void filters(int all) {
        page.locator("#ss-mrn").fill("");
        ss.tap("Clear");
        ss.lastYear("ss-from", "ss-to");
        ss.tap("Both");
        ss.fresh();
        String group = ss.option("ss-grp", "Bed", "Group");
        page.waitForTimeout(1200);
        String sub = ss.option("ss-sub", "", "Sub group");
        boolean ok = ss.ok();
        int n = ss.services().size();
        result("Filter by Group and Sub group", "Select a group and a sub group and click Search", "Only services of this group are listed", ok && !ss.request.contains("\"groupId\":0") && !ss.request.contains("\"subGroupId\":0") && n <= Math.max(all, 0), group + ", " + sub + ": " + n + " service(s)", "The group or the sub group was not used in the search.");
        ss.tap("Clear");
        ss.lastYear("ss-from", "ss-to");
        ss.tap("Both");
        ss.fresh();
        String plan = ss.option("ss-hp", "", "Health plan");
        ok = ss.ok();
        n = ss.services().size();
        result("Filter by Health plan", "Select a health plan and click Search", "Only services of this health plan are listed", ok && !ss.request.contains("\"healthPlanId\":0") && n <= Math.max(all, 0), plan + ": " + n + " service(s)", "The health plan was not used in the search.");
    }

    private void plan(String type) {
        String status = found.get(type + " Pending").isEmpty() ? "Completed" : "Pending";
        ss.tap("Clear");
        ss.lastYear("ss-from", "ss-to");
        ss.tap(type); ss.tap(status);
        List<JsonObject> list = ss.services();
        if (list.isEmpty()) { result("Select a service", "Search again", "The services are listed", false, "", "No service is listed now."); return; }
        JsonObject s = list.get(0);
        String name = of(s, "serviceitemname") + " of " + of(s, "name") + " (" + of(s, "mrno") + ")";
        int units = ss.openService(0);
        if (!result("Select a service", "Click the service " + name, "One line for each unit is shown under Schedule", units == Math.max(1, (int) Double.parseDouble(of(s, "quantity"))), units + " line(s), planned: " + ss.planned(1), units + " line(s) are shown for quantity " + of(s, "quantity") + ".")) return;
        ss.plan(1, null, "");
        refused("Save", "Save without a schedule date", "Empty the schedule date and click Save", "A message asks for the schedule date", "The schedule is sent to be saved without a date.");
        LocalDate day = ss.now().plusDays(1);
        String remark = "Test schedule " + ss.stamp;
        for (int i = 1; i <= units; i++) ss.plan(i, day, remark);
        ss.fresh();
        ss.letSave = true;
        try { ss.tapAndWait("Save", 20000); } finally { ss.letSave = false; }
        if (!saved(ss, "Save - verify success toast message", "Enter the schedule date " + day.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " and the remark \"" + remark + "\" and click Save; read the message shown")) return;
        String stored = "", where = "";
        for (String look : List.of("Pending", "Completed")) {
            ss.tap(type);
            ss.lastYear("ss-from", "ss-to");
            ss.tap(look);
            List<JsonObject> now = ss.services();
            for (int i = 0; i < now.size() && stored.isEmpty(); i++)
                if (of(now.get(i), "id").equals(of(s, "id")) || of(now.get(i), "chargeid").equals(of(s, "chargeid"))) { ss.openService(i); stored = ss.planned(1); where = look; }
            if (!stored.isEmpty()) break;
        }
        ss.lastToast = "";
        result("Save - verify entered data is stored", "Search again and select the same service", "The schedule date and the remark are shown", stored.equals(day + " " + remark), "Stored under " + where + ": " + stored, stored.isEmpty() ? "The service is not listed any more, under Pending or Completed." : "The schedule shows \"" + stored + "\" instead of \"" + day + " " + remark + "\".");
    }
}
