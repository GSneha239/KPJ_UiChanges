package com.kpj.tests.AncillaryServices_page.HouseKeeping_page;

import java.util.ArrayList;
import java.util.List;

public class EmployeeTracking extends HouseKeepingTestBase {

    public EmployeeTracking() { super("AncillaryServices_HouseKeeping_EmployeeTracking"); }

    public static void main(String[] args) { new EmployeeTracking().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - House Keeping - Employee Tracking", "Ancillary Services > House Keeping > Employee Tracking",
                "Select an employee with activities assigned today, set a status and a remark, then OK.");
        var et = new com.kpj.pages.AncillaryServices_page.HouseKeeping_page.EmployeeTracking(page);
        if (!open(et, "House Keeping -> Employee Tracking")) return;

        String preferred = System.getProperty("employee", "Employee 2");
        List<String> all = et.employees();
        List<String> candidates = new ArrayList<>();
        if (all.contains(preferred)) candidates.add(preferred);
        for (String e : all) if (candidates.size() < Integer.getInteger("employees", 5) && !candidates.contains(e)) candidates.add(e);
        if (candidates.isEmpty()) {
            check("Select employee name", "Open the Employee Name list", "Employees are offered", false, "The list is empty");
            return;
        }

        List<String> errors = new ArrayList<>();
        String employee = find(et, candidates, errors);
        if (employee.isEmpty() && errors.isEmpty() && write) {
            if (assignActivityToday(candidates.get(0))) {
                if (!open(et, "House Keeping -> Employee Tracking")) return;
                employee = find(et, candidates.subList(0, 1), errors);
            }
        }
        if (!errors.isEmpty()) {
            check("Select employee name", "Select an employee and Search", "The assigned activities are returned", false, "The search did not work", errors.toString());
            return;
        }
        if (employee.isEmpty()) {
            not("BLOCKED", "Select employee name", "Select an employee with activities today", "An employee with activities is selected",
                    "none of these employees has an activity assigned on " + TODAY + ": " + candidates);
            for (String s : new String[]{"Verify tasks or data appear in Activities Assigned", "Select status", "Enter remark", "Click OK and verify the success message"})
                not("BLOCKED", s, s, "Needs an assigned activity", "no assigned activity");
            finish();
            return;
        }
        check("Select employee name", "Select an employee with activities today", "An employee with activities is selected", true, employee);
        int rows = et.editableRows().count();
        if (!check("Verify tasks or data appear in Activities Assigned", "Read the Activities Assigned table", "Rows are listed and can be edited", rows > 0,
                rows + " editable row(s)", "Rows: " + et.assignedRows())) return;

        String status = et.selectStatus(List.of("In Progress", "Pending"));
        boolean statusOk = check("Select status", "Select a Status in the first row", "A status is selected", !status.isEmpty(), "Status = " + status);
        String remark = "QA auto remark - Employee Tracking " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("ddMMyy HHmmss"));
        boolean remarkOk = check("Enter remark", "Enter a unique Remark in the same row", "The remark is accepted", et.enterRemark(remark), remark, et.problem);
        if (writeStep(statusOk && remarkOk, "Click OK and verify the success message", "Click OK", () -> et.write("OK"))) {
            et.searchAndWait();
            String[] now = et.firstRow();
            check("Verify the status and remark are kept", "Search again and read the row", "The row shows the saved status and remark",
                    now[0].equals(status) && now[1].equals(remark), now[0] + " / " + now[1]);
        }
        addSummary("Employee", employee);
        finish();
    }

    /** The first of the employees whose search returns a row that can be edited, or "". */
    private String find(com.kpj.pages.AncillaryServices_page.HouseKeeping_page.EmployeeTracking et, List<String> names, List<String> errors) {
        for (String name : names) {
            if (!et.selectEmployee(name)) continue;
            String why = et.searchAndWait();
            if (!why.isEmpty()) { errors.add(name + ": " + why); return ""; }
            if (!et.assignedRows().isEmpty()) return name;
        }
        return "";
    }
}
