package com.kpj.pages.AncillaryServices_page.MRD_page;

import com.kpj.pages.ModuleScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/** Ancillary Services &gt; MRD &gt; Patient Merge. Merge itself is never clicked: it joins two patient records for good. */
public class PatientMerge extends ModuleScreen {

    public PatientMerge(Page page) { super(page, "Ancillary Services", "MRD", "Patient Merge", "/config/patient-merge"); }

    public boolean findPatientToKeep(String mrn) {
        problems.clear();
        type("pm-mrn-keep", mrn, "MRN of the patient to keep");
        click(press("Find Patient").first(), "Find Patient");
        try { page.locator("main").getByText("MRN: " + mrn).first().waitFor(new Locator.WaitForOptions().setTimeout(15000)); }
        catch (Exception e) { problems.add("the details of patient " + mrn + " were not shown"); }
        return ok();
    }

    /** MRNs offered by the Search Patient window for deceased patients; those have no visit in progress. */
    public List<String> searchPatients(String name) {
        problems.clear();
        List<String> out = new ArrayList<>();
        try {
            press("Search Patient").last().click(new Locator.ClickOptions().setTimeout(8000));
            dialogButton("Deceased").click(new Locator.ClickOptions().setTimeout(8000));
            page.locator("#ps-name").fill(name);
            dialogButton("Search").click(new Locator.ClickOptions().setTimeout(8000));
            for (int i = 0; i < 40 && dialog().locator("tbody tr td:nth-child(3)").count() == 0; i++) page.waitForTimeout(500);
            for (Locator row : dialog().locator("tbody tr").all())
                if (row.locator("td").count() > 3) { String mrn = row.locator("td").nth(2).innerText().trim(); if (!mrn.isEmpty() && !out.contains(mrn)) out.add(mrn); }
            page.keyboard().press("Escape");
            page.waitForTimeout(500);
            if (page.locator("[role=dialog]:visible").count() > 0) dialogButton("Close|Cancel|×").click(new Locator.ClickOptions().setTimeout(5000));
        } catch (Exception e) { System.out.println("PatientMerge.searchPatients: " + e.getMessage()); problems.add("the Search Patient window could not be used"); }
        return out;
    }

    /** Finds the duplicate patient and clicks Add; returns the message when the patient is refused, "" when added. */
    public String addDuplicate(String mrn) {
        problems.clear();
        for (int i = 0; i < 24 && page.locator(".toast:visible").count() > 0; i++) page.waitForTimeout(250);
        type("pm-mrn-dup", mrn, "MRN of the duplicate patient");
        click(press("Find Patient").last(), "Find Patient");
        page.waitForTimeout(2500);
        click(press("Add").last(), "Add");
        for (int i = 0; i < 20; i++) {
            if (!listed(mrn).isEmpty()) return "";
            if (page.locator(".toast:visible").count() > 0) return page.locator(".toast:visible").first().innerText().replaceAll("\\s+", " ").trim();
            page.waitForTimeout(300);
        }
        return "no message was shown";
    }

    /** The row of the Patient List table for this MRN, or "". */
    public String listed(String mrn) { return tableRows().stream().filter(r -> r.startsWith(mrn + " |")).findFirst().orElse(""); }

    public String enterReason() {
        problems.clear();
        choose("pm-reason", "Duplicate MRN Created", "Reason");
        page.waitForTimeout(400);
        type("pm-remark", "Automation check, not merged", "Remark");
        return "Reason Duplicate MRN Created, Remark Automation check, not merged";
    }

    public boolean cancel(String mrn) {
        problems.clear();
        click(press("Cancel").last(), "Cancel");
        page.waitForTimeout(1200);
        return ok() && listed(mrn).isEmpty() && page.locator("#pm-mrn-keep").inputValue().isEmpty();
    }
}
