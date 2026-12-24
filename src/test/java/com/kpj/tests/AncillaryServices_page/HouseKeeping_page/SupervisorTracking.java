package com.kpj.tests.AncillaryServices_page.HouseKeeping_page;

import java.util.ArrayList;
import java.util.List;

public class SupervisorTracking extends HouseKeepingTestBase {

    public SupervisorTracking() { super("AncillaryServices_HouseKeeping_SupervisorTracking"); }

    public static void main(String[] args) { new SupervisorTracking().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - House Keeping - Supervisor Tracking", "Ancillary Services > House Keeping > Supervisor Tracking",
                "Select an employee and dates, choose Activity, Status and Remark, then Change.");
        String employee = System.getProperty("employee", "Employee 2");
        var st = new com.kpj.pages.AncillaryServices_page.HouseKeeping_page.SupervisorTracking(page);
        if (!open(st, "House Keeping -> Supervisor Tracking")) return;
        boolean selected = st.selectEmployee(employee);
        if (!check("Select Employee Name", "Select " + employee, "The Employee is selected", selected, "Employee = " + employee)) return;
        String from = st.enter("From Date", TODAY), to = st.enter("To Date", TODAY);
        if (!check("Enter from date and to date", "Enter today as From and To Date", "Both dates are entered", from.equals(TODAY) && to.equals(TODAY),
                from + " / " + to, st.problem)) return;
        String error = st.searchAndWait();
        if (error.isEmpty() && st.assignedRows().isEmpty() && write) {
            if (assignActivityToday(employee)) {
                if (!open(st, "House Keeping -> Supervisor Tracking")) return;
                st.selectEmployee(employee);
                st.enter("From Date", TODAY);
                st.enter("To Date", TODAY);
                error = st.searchAndWait();
            }
        }
        if (!check("Search the assigned activities", "Click Search", "The search completes", error.isEmpty(),
                error.isEmpty() ? "Search completed" : "The search did not work", error)) return;

        List<List<String>> rows = st.assignedRows();
        if (rows.isEmpty()) {
            not("BLOCKED", "Verify data populated in Activities Assigned", "Read Activities Assigned", "At least one row is shown",
                    "no activity is assigned to " + employee + " on " + TODAY);
            for (String s : new String[]{"Select activity", "Select status", "Enter remark", "Click Change & success toast"})
                not("BLOCKED", s, s, "Needs an assigned activity", "no assigned activity");
            finish();
            return;
        }
        check("Verify data populated in Activities Assigned", "Read Activities Assigned", "At least one row is shown", true, rows.size() + " row(s): " + rows);

        String activity = System.getProperty("activity", "Cleaning");
        String wanted = rows.stream().anyMatch(r -> r.contains(activity)) ? activity
                : st.realOptions("Activity").stream().filter(o -> rows.stream().anyMatch(r -> r.contains(o))).findFirst().orElse(activity);
        String picked = st.chooseExact("Activity", wanted);
        boolean activityOk = check("Select activity", "Select an assigned Activity", "The Activity is selected", !picked.isEmpty(), "Activity = " + picked);
        String status = st.chooseAny("Status", System.getProperty("status", "Completed"), 0);
        boolean statusOk = check("Select status", "Select Status", "The Status is selected", !status.isEmpty(), "Status = " + status);
        String remark = System.getProperty("remark", "AutoTest remark " + System.currentTimeMillis());
        String held = st.enter("Remark", remark);
        boolean remarkOk = check("Enter remark", "Enter the Remark", "The Remark is entered", held.equals(remark), "Remark = " + held, st.problem);
        writeStep(activityOk && statusOk && remarkOk, "Click Change & success toast", "Click Change", () -> st.write("Change"));
        finish();
    }
}
