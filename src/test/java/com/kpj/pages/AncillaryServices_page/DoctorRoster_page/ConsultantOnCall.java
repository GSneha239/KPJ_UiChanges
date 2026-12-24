package com.kpj.pages.AncillaryServices_page.DoctorRoster_page;

import com.microsoft.playwright.Page;

/** Ancillary Services &gt; Doctor Roster &gt; <b>Consultant On Call</b> on the redesigned (L2) application. */
public class ConsultantOnCall extends DoctorRosterScreen {

    public ConsultantOnCall(Page page) { super(page); }

    public String lastDoctor = "", lastDuty = "", lastRoom = "";

    @Override
    protected String routePath() { return "/ancillary/consultant-on-call"; }

    /** Dates as yyyy-MM-dd. Takes a random Department that has doctors (up to 10 are tried). */
    public String selectDatesAndDepartment(String fromDate, String toDate) {
        String dates = setDates(fromDate, toDate);
        lastDepartment = "(no-option)";
        int tried = 0;
        for (String d : shuffledOptions("Department")) {
            lastDepartment = choose("Department", d);
            page.waitForTimeout(1500);
            if (!realOptions("Doctor").isEmpty() || ++tried >= 10) break;
        }
        String out = dates + " | Department=" + lastDepartment;
        System.out.println("ConsultantOnCall: " + out);
        return out;
    }

    public boolean datesAndDepartmentSet() { return isReal(lastFromDate) && isReal(lastToDate) && isReal(lastDepartment); }

    public String selectDoctorDutyAndRoom() {
        lastDoctor = chooseRandom("Doctor");
        lastDuty = chooseRandom("Duty");
        lastRoom = chooseRandom("Consultation Room");
        String out = "Doctor=" + lastDoctor + " | Duty=" + lastDuty + " | ConsultationRoom=" + lastRoom;
        System.out.println("ConsultantOnCall: " + out);
        return out;
    }

    public boolean doctorDutyRoomSelected() { return isReal(lastDoctor) && isReal(lastDuty) && isReal(lastRoom); }
}
