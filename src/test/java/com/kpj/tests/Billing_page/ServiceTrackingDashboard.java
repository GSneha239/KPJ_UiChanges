package com.kpj.tests.Billing_page;

import com.google.gson.JsonObject;
import com.kpj.tests.BillingFlow;

import java.util.List;

/** Billing &gt; Service Tracking Dashboard of the redesigned nHIS UI: the four numbers, the list of today's cases and Refresh. Nothing is saved. */
public class ServiceTrackingDashboard extends BillingFlow {

    private static final List<String> TILES = List.of("Case Accepted", "Case Started", "Case Completed", "Utilized Time (Min)");

    public ServiceTrackingDashboard() { super("Billing_Service Tracking Dashboard"); }

    public static void main(String[] args) {
        ServiceTrackingDashboard t = new ServiceTrackingDashboard();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Billing - Service Tracking Dashboard", "Billing > Service Tracking Dashboard", "Check the numbers of today's cases, the list and Refresh. Nothing is saved.");
        var sd = new com.kpj.pages.Billing_page.ServiceTrackingDashboard(page);
        if (!start(sd)) return;
        action("numbers", () -> {
            StringBuilder shown = new StringBuilder();
            boolean ok = true;
            for (String t : TILES) { int n = sd.tile(t); ok &= n >= 0; shown.append(shown.length() > 0 ? ", " : "").append(t).append(' ').append(n < 0 ? "not shown" : n); }
            result("Numbers of today's cases", "Look at the four numbers", "All four numbers are shown", ok, shown.toString(), "A number is missing: " + shown + ".");
        });
        action("refresh", () -> {
            List<JsonObject> cases = sd.refresh();
            int rows = sd.number("Service Tracking (\\d+) row");
            result("Refresh", "Click Refresh", "The list is read again", sd.ok() && rows == cases.size(), rows + " case(s) today", "The list shows " + rows + " row(s), but there are " + cases.size() + " case(s).");
            result("List of today's cases", "Look at the list", "The cases are listed, or the list says that there are none", cases.isEmpty() ? sd.text().contains("No Data Available") : !sd.rows().isEmpty() || rows > 0, cases.isEmpty() ? "\"No Data Available\" is shown: there is no case today" : first(sd.rows()), "The list is empty and says nothing.");
            int accepted = sd.tile("Case Accepted"), started = sd.tile("Case Started"), completed = sd.tile("Case Completed");
            result("Numbers and list agree", "Compare the numbers with the list", "No number is higher than the number of cases", Math.max(accepted, Math.max(started, completed)) <= cases.size(), "Accepted " + accepted + ", started " + started + ", completed " + completed + ", " + cases.size() + " case(s) listed", "Accepted " + accepted + ", started " + started + ", completed " + completed + ", but only " + cases.size() + " case(s) are listed.");
        });
        summary();
    }
}
