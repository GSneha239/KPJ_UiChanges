package com.kpj.tests.Ip;

/** IP > Admission List > List View (/ipd/admission-list). */
public class OccupancyListUiTest extends OccupancyListUiBase {
    public OccupancyListUiTest() { super("Ip_OccupancyList", "List View", "/ipd/admission-list", "Admission List"); }

    @Override
    protected String description() { return "Filters, the admitted test patient, the footer actions (read-only ones clicked, the others only checked) and Export To Excel."; }
}
