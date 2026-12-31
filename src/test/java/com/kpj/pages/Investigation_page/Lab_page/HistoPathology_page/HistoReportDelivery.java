package com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page;

import com.microsoft.playwright.Page;

/** Histo Report Delivery: marks finished histology reports as delivered. */
public class HistoReportDelivery extends HistoScreen {

    private static final int DAYS = Integer.getInteger("histo.delivery.days", 15);

    public HistoReportDelivery(Page page) { super(page, "Histo Report Delivery", "/investigation/histo/report-delivery"); }

    /** The last 15 days, all patient types and the histology sub group. */
    public String enterFilter(String delivered) {
        fresh();
        String dates = "From Date " + enterDate("rdFrom", now().minusDays(DAYS), "From Date") + ", To Date " + enterDate("rdTo", now(), "To Date") + ", " + wholeDay("rdFromT", "rdToT");
        box("All", true);
        box(delivered, true);
        return dates + ", Patient Type All, " + delivered + ", Sub Group " + pickIn("rdSg", SUB_GROUP, "Sub Group");
    }

    /** Who delivers is filled in by the screen and cannot be changed. */
    public String deliveredBy() {
        String by = String.valueOf(page.evaluate("() => { const s = document.getElementById('rdBy'); return s && s.selectedOptions[0] ? s.selectedOptions[0].text.trim() : ''; }"));
        if (by.isEmpty() || by.equalsIgnoreCase("Select")) problems.add("Delivered By is empty and cannot be changed");
        return by;
    }
}
