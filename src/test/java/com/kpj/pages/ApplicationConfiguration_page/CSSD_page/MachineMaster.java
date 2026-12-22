package com.kpj.pages.ApplicationConfiguration_page.CSSD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; CSSD Configuration &gt; <b>Machine Master</b> in the redesigned nHIS UI. */
public class MachineMaster extends MasterScreen {

    public MachineMaster(Page page) { super(page, "Machine Master", "/ancillary/config/machine-master"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("", "Steam Autoclave");
        type("adm-code", lastCode, "Code"); // the box accepts digits only
        type("adm-machinename", lastRemark, "Machine Name");
        String type = select(dropdown("adm-sterilizationtypeid"), "High-pressure steam", new Locator.FilterOptions().setHasText("High-pressure steam"), "Sterilization Type");
        type("adm-sterilizationtemperature", "134", "Sterilization Temperature");
        String unit = select(dropdown("adm-sterilizationtemperatureunitid"), "celsius", new Locator.FilterOptions().setHasText("celsius"), "Temperature Unit");
        type("adm-sterilizationpressure", "2", "Sterilization Pressure");
        type("adm-manufacturername", "Getinge", "Manufacturer's Name");
        type("adm-batchnumber", "B" + lastCode, "Batch Number");
        type("adm-idealnumberoftrays", "10", "Ideal Number Of Trays");
        return "Code = " + lastCode + ", Machine Name = " + lastRemark + ", Sterilization Type = " + type + ", Temperature = 134 " + unit
                + ", Pressure = 2, Manufacturer = Getinge, Batch Number = B" + lastCode + ", Ideal Number Of Trays = 10";
    }

    private Locator dropdown(String id) {
        return page.locator("p-select").filter(new Locator.FilterOptions().setHas(page.locator("#" + id)));
    }
}
