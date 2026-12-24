package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Location &gt; <b>Hospital Location</b> (menu label "Location Master") in the redesigned nHIS UI. It has no Add. */
public class HospitalLocation extends LocationScreen {

    public HospitalLocation(Page page) {
        super(page, "Location Master", "/config/location/locations", "Filter Code");
        lastCode = "01";
        lastRemark = LOCATION;
    }
}
