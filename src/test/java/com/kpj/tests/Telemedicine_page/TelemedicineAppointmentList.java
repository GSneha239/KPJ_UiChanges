package com.kpj.tests.Telemedicine_page;

import com.kpj.tests.Op_Page.Appointment.AppointmentListUiTest;

/**
 * Telemedicine &gt; <b>Appointment List</b> (/telemedicine/appointments) on the redesigned UI - the same list screen as
 * OP &gt; Appointment &gt; Appointment List (filters f-from / f-to / f-mrn, same footer actions), entered from the Telemedicine menu.
 * Runs every footer action of {@link AppointmentListUiTest}: History, Change Executor, Request / Return MRD File,
 * Reschedule, Cancel Appointment and Registration - only on the booking scripts' own test patients.
 */
public class TelemedicineAppointmentList extends AppointmentListUiTest {

    public TelemedicineAppointmentList() { super("Telemedicine_AppointmentList"); }

    public static void main(String[] args) {
        TelemedicineAppointmentList t = new TelemedicineAppointmentList();
        try { t.run(); } finally { t.stop(); }
    }

    @Override
    protected String listPath() { return "/telemedicine/appointments"; }

    /** The Telemedicine booking forms (new / existing patient) are known, so this list books its own test appointments first. */
    @Override
    protected boolean bookOwnData() { return true; }

    /** "AVisit Mark" exists only on the redesigned UI; the old devhis list has the other seven. */
    @Override
    protected String[] statuses() {
        return new String[]{"Booked", "Arrived", "Completed", "No Show", "Cancelled", "Rescheduled", "Deceased", "AVisit Mark"};
    }

    @Override
    protected String[] metaInfo() {
        return new String[]{"Telemedicine - Appointment List", "Telemedicine > Appointment List (/telemedicine/appointments)",
                "&#9888; History, Change Executor, MRD request / return, Reschedule, Cancel and Registration on test appointments."};
    }
}
