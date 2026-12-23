package com.kpj.tests.AncillaryServices_page.HouseKeeping_page;

import java.util.ArrayList;
import java.util.List;

public class HouseKeepingSchedule extends HouseKeepingTestBase {

    public HouseKeepingSchedule() { super("AncillaryServices_HouseKeeping_HouseKeepingSchedule"); }

    public static void main(String[] args) { new HouseKeepingSchedule().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - House Keeping - House Keeping Schedule", "Ancillary Services > House Keeping > House Keeping Schedule",
                "Create a schedule template, then assign a schedule to an employee.");
        var hk = new com.kpj.pages.AncillaryServices_page.HouseKeeping_page.HouseKeepingSchedule(page);
        if (!open(hk, "House Keeping -> House Keeping Schedule")) return;

        if (!check("Click Schedule Template tab", "Open the Schedule Template tab", "The template form is shown", hk.tab("Schedule Template"), "Tab opened")) return;
        String template = System.getProperty("templateName", "AutoTest Template " + System.currentTimeMillis());
        String name = hk.enter("Name of Schedule Template", template);
        boolean nameOk = check("Enter name of Schedule Template", "Enter the template name", "The name is entered", name.equals(template), "Name = " + name, hk.problem);
        String activity = hk.chooseAny("Activity", System.getProperty("activity"), 0), day = hk.chooseAny("Day", System.getProperty("day"), 0);
        boolean chosen = check("Select Activity and Day", "Select an Activity and a Day", "Both are selected", !activity.isEmpty() && !day.isEmpty(),
                "Activity = " + activity + ", Day = " + day);
        List<List<String>> rows = hk.add();
        boolean added = check("Click Add", "Click Add", "A row is added to Activities Performed", !rows.isEmpty(),
                rows.isEmpty() ? "No row was added. " + hk.feedback(2000) : rows.toString());
        boolean details = check("Verify Activities Performed details", "Check the new row", "The row shows the selected Activity and Day",
                rows.stream().anyMatch(r -> r.get(0).equals(activity) && r.get(1).equals(day)), rows.toString());
        boolean templateSaved = writeStep(nameOk && chosen && added && details, "Click Save Template & success toast", "Click Save Template",
                () -> hk.write("Save Template"));
        if (templateSaved) {
            boolean listed = hk.waitTemplate(template);
            check("Verify saved template name in Schedule Template Name list", "Read the template list", "The new template is listed", listed, hk.templateNames().toString());
        } else {
            not(write ? "BLOCKED" : "NOT RUN", "Verify saved template name in Schedule Template Name list", "Read the template list",
                    "The new template is listed", "no template was saved");
        }

        if (!check("Click Assigning Schedule tab", "Open the Assigning Schedule tab", "The assigning form is shown", hk.tab("Assigning Schedule"), "Tab opened")) return;
        boolean scheduleOk;
        String schedule = "";
        if (write && !templateSaved) {
            not("BLOCKED", "Select Schedule", "Select the schedule just saved", "A schedule is selected", "the new template was not saved");
            scheduleOk = false;
        } else {
            schedule = write ? hk.chooseExact("Schedule", template) : hk.chooseAny("Schedule", null, 0);
            if (!write && schedule.isEmpty()) {
                not("BLOCKED", "Select Schedule", "Select an existing schedule", "A schedule is selected", "there is no saved schedule template");
                finish();
                return;
            }
            scheduleOk = check("Select Schedule", write ? "Select the schedule just saved" : "Select an existing schedule", "A schedule is selected",
                    !schedule.isEmpty(), "Schedule = " + schedule);
        }
        String employee = System.getProperty("employee", "Employee 2");
        String why = hk.pick("Employee Name", employee);
        boolean employeeOk = check("Select Employee Name", "Select an Employee Name", "An Employee is selected", why.isEmpty(), "Employee = " + employee, why);
        String date = hk.enter("Assigned Date", TODAY);
        boolean dateOk = check("Enter assigned date", "Enter today's date", "The date is entered", date.equals(TODAY), "Assigned Date = " + date, hk.problem);

        boolean firstOk = false;
        if (scheduleOk && employeeOk) {
            List<List<String>> first = hk.add();
            firstOk = check("Click Add (from Schedule)", "Click Add with Schedule, Employee and date set", "A row is listed in Assigned/Change Activities",
                    !first.isEmpty(), first.isEmpty() ? "No row. " + hk.feedback(2000) : first.toString());
        } else {
            not("BLOCKED", "Click Add (from Schedule)", "Click Add", "A row is listed", "a schedule and an employee are needed first");
        }
        String a = hk.chooseAny("Activity", System.getProperty("assignActivity", "Cleaning"), 0), d = hk.chooseAny("Day", System.getProperty("assignDay", "Monday"), 0);
        boolean pairOk = check("Select Activity and Day (assigning)", "Select Activity and Day", "Both are selected", !a.isEmpty() && !d.isEmpty(),
                "Activity = " + a + ", Day = " + d);
        String wanted = System.getProperty("duration", "30");
        String duration = hk.enter("Duration (mins)", wanted);
        boolean durationOk = check("Enter duration", "Enter the Duration in minutes", "The Duration is entered", duration.equals(wanted), "Duration = " + duration, hk.problem);
        boolean secondOk = false;
        if (employeeOk && pairOk) {
            List<List<String>> second = hk.add();
            secondOk = check("Click Add (manual)", "Click Add with Activity, Day and Duration set", "A row shows the selected Activity, Day and Duration",
                    second.stream().anyMatch(r -> r.size() > 3 && r.get(0).equals(a) && r.get(1).equals(d) && r.get(3).equals(wanted)), second.toString());
        } else {
            not("BLOCKED", "Click Add (manual)", "Click Add", "A row is listed", "an employee, activity and day are needed first");
        }
        writeStep(scheduleOk && employeeOk && dateOk && firstOk && durationOk && secondOk, "Click Save Schedule & success toast", "Click Save Schedule",
                () -> hk.write("Save Schedule"));
        addSummary("Schedule / Employee", schedule + " / " + employee);
        finish();
    }
}
