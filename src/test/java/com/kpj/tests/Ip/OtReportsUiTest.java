package com.kpj.tests.Ip;

import java.util.List;

/**
 * Report &gt; Report Console &gt; OT Reports on the new UI: every report the group lists, with the steps and options
 * (-Dfr.only, -Dfr.from, -Dfr.to) of {@link ReportGroupUiBase}. Starts from 01/01/2026: the only OT TAT record is of February 2026. Read only.
 */
public class OtReportsUiTest extends ReportGroupUiBase {

    public OtReportsUiTest() { super("Report_OTReports", "OT Reports", List.of(), "01/01/2026"); }
}
