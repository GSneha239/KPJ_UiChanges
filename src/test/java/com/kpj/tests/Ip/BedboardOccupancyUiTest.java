package com.kpj.tests.Ip;

/** IP > Bedboard Occupancy List (/ipd/bedboard-occupancy). */
public class BedboardOccupancyUiTest extends OccupancyListUiBase {
    public BedboardOccupancyUiTest() { super("Ip_BedboardOccupancy", "Bedboard Occupancy List", "/ipd/bedboard-occupancy"); }

    @Override
    protected String description() { return "Filters, the admitted test patient, the footer actions (read-only ones clicked, the others only checked) and Export To Excel."; }
}
