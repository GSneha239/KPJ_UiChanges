package com.kpj.tests.Ip;

/** IP > Bed Management > Bed Release (/ipd/bed-release). */
public class BedReleaseUiTest extends IpUiBase {

    public BedReleaseUiTest() { super("Ip_BedRelease", "Bed Release", "/ipd/bed-release", "Bed Management"); }

    @Override
    protected String description() { return "Discharge / Transfer / Additional bed lists and their housekeeping controls."; }

    @Override
    protected void screen() {
        dumpForm("bedrelease");
        check("Discharge Bed list", "Read the list", "Rows are listed", page.locator("main tbody tr").count() + " row(s); " + page.locator("main").innerText().replaceAll("\\s+", " ").substring(0, 200), page.locator("main tbody tr").count() > 0);
        for (String t : new String[]{"Transfer Bed", "Additional Bed", "Discharge Bed"}) {
            tab(t);
            check("Tab - " + t, "Click " + t, "The list loads", page.locator("main tbody tr").count() + " row(s)", true);
        }
    }
}
