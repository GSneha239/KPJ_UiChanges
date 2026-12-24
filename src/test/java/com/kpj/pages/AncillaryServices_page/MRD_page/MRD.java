package com.kpj.pages.AncillaryServices_page.MRD_page;

import com.kpj.pages.ModuleScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.List;

/** Ancillary Services &gt; MRD &gt; MRD: the storage of patient files, with CPT codes, deficiency check list and notes. */
public class MRD extends ModuleScreen {

    public final String stamp = String.format("%07d", (System.currentTimeMillis() / 100) % 10000000);
    public final String tag = "Automation file " + stamp;

    /** The date range of the last search in the list. */
    public String lastDates = "";

    public MRD(Page page) { super(page, "Ancillary Services", "MRD", "MRD", "/ancillary/mrd-files"); }

    public boolean findPatient(String mrn) {
        problems.clear();
        click(press("All").first(), "All");
        type("meMrn", mrn, "MRN");
        click(press("Find").first(), "Find");
        try { page.locator("main").getByText("MRN: " + mrn).first().waitFor(new Locator.WaitForOptions().setTimeout(15000)); }
        catch (Exception e) { problems.add("the details of patient " + mrn + " were not shown"); }
        page.waitForTimeout(1000);
        return ok();
    }

    /** The buttons at the bottom have the same names as the tabs above, so the last one is the button. */
    private boolean openPopup(String button) {
        click(press(button).last(), button);
        try { page.locator("[role=dialog]:visible").first().waitFor(new Locator.WaitForOptions().setTimeout(10000)); page.waitForTimeout(800); }
        catch (Exception e) { problems.add("the " + button + " window did not open"); }
        return ok();
    }

    public String fillAllocation() {
        problems.clear();
        if (!openPopup("Allocation")) return "";
        String type = firstOf("alT", "File Type"), patient = firstOf("alP", "MRD Patient Type"), location = firstOf("alL", "Allocation Location");
        type("alTag", tag, "Classification Tag");
        choose("alR", "Rack 1", "Rack");
        page.waitForTimeout(1500);
        String row = firstOf("alW", "Row");
        return "File Type " + type + ", MRD Patient Type " + patient + ", Allocation Location " + location + ", Classification Tag " + tag + ", Rack 1, Row " + row;
    }

    /** Selects the first real entry of a dropdown. */
    private String firstOf(String id, String what) {
        try {
            Locator list = page.locator("#" + id);
            for (int i = 0; i < 20 && list.locator("option").count() < 2; i++) page.waitForTimeout(250);
            String label = list.locator("option").nth(1).textContent().trim();
            choose(id, label, what);
            return label;
        } catch (Exception e) { problems.add(what + " has no entry to select"); return ""; }
    }

    public String savePopup() { return save(dialogButton("Save"), "Save"); }

    /** The row of a tab that contains {@code text}, or "". */
    public String rowInTab(String tab, String text) {
        for (int i = 0; i < 40 && page.locator("[role=dialog]:visible").count() > 0; i++) page.waitForTimeout(250);
        click(press(tab).first(), tab);
        for (int i = 0; i < 10; i++) {
            for (String row : tableRows()) if (row.contains(text)) return row;
            page.waitForTimeout(500);
        }
        return "";
    }

    /** The file of this run in the Allocated tab. */
    private Locator file() { return page.locator("main tbody tr").filter(new Locator.FilterOptions().setHasText(tag)).first(); }

    /** The window that opened, or the message shown instead. */
    private boolean opened(String button) {
        String message = "";
        for (int i = 0; i < 24; i++) {
            if (page.locator("[role=dialog]:visible").count() > 0) { page.waitForTimeout(1000); return true; }
            if (page.locator(".toast:visible").count() > 0) message = page.locator(".toast:visible").first().innerText().replaceAll("\\s+", " ").trim();
            page.waitForTimeout(250);
        }
        lastToast = message;
        problems.add("the " + button + " window did not open" + (message.isEmpty() ? "" : ". Message shown: \"" + message + "\""));
        return false;
    }

    public void closeWindow() {
        for (int i = 0; i < 3 && page.locator("[role=dialog]:visible").count() > 0; i++) {
            Locator close = dialog().locator("button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*(Close|Cancel)\\s*$")));
            try {
                if (close.count() > 0) close.last().click(new Locator.ClickOptions().setTimeout(5000));
                else page.keyboard().press("Escape");
            } catch (Exception e) { page.keyboard().press("Escape"); }
            page.waitForTimeout(800);
        }
    }

    public String windowText() { return dialog().innerText().replaceAll("\\s+", " ").trim(); }

    /** Opens a tab and returns its column headings. */
    public List<String> tabHeadings(String tab) {
        begin();
        closeWindow();
        click(press(tab).first(), tab);
        page.waitForTimeout(1200);
        return page.locator("main thead th:visible").allInnerTexts();
    }

    /** Opens the storage details of the file (View), enters another tag and updates. The window offers Update only for a selected file. */
    public String updateAllocation() {
        begin();
        if (!selectFile()) return "";
        click(file().locator("button, a").filter(new Locator.FilterOptions().setHasText("View")).first(), "View");
        if (!ok() || !opened("MRD Details")) return "";
        type("alTag", tag + " updated", "Classification Tag");
        return ok() ? save(dialogButton("Update"), "Update") : "";
    }

    /** The storage audit trail of the file. */
    public String storageLog() {
        begin();
        closeWindow();
        click(press("Allocated").first(), "Allocated");
        page.waitForTimeout(800);
        click(file().locator("button, a").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*Log\\s*$"))).first(), "Log");
        return ok() && opened("Storage Allocation Audit Trail") ? windowText() : "";
    }

    private boolean selectFile() {
        try {
            click(press("Allocated").first(), "Allocated");
            page.waitForTimeout(500);
            // a click on a selected row clears the selection, so only an unselected one is clicked
            for (int i = 0; i < 3 && !String.valueOf(file().getAttribute("class")).contains("sel"); i++) { file().locator("td").nth(1).click(new Locator.ClickOptions().setTimeout(8000)); page.waitForTimeout(500); }
            return true;
        } catch (Exception e) { problems.add("the allocated file could not be selected"); return false; }
    }

    /** What the File Status tab shows for the file, as "Status: Allocated, ...". */
    public String fileStatus() {
        begin();
        if (!selectFile()) return "";
        click(press("File Status").first(), "File Status");
        page.waitForTimeout(1500);
        return String.valueOf(page.evaluate("() => ['File Storage Location','Department','Status','Patient Department','Admission Date','Ward Name'].map(n => { const l = [...document.querySelectorAll('main label')].filter(e => e.offsetParent && e.textContent.trim() === n).pop();"
                + " if (!l) return ''; const i = (l.htmlFor && document.getElementById(l.htmlFor)) || l.parentElement.querySelector('input,textarea'); const v = i ? i.value.trim() : ''; return v ? n + ': ' + v : ''; }).filter(Boolean).join(', ')"));
    }

    /** Selects the file and clicks Request, Transfer or Return. */
    public boolean openMovement(String button) {
        begin();
        for (int i = 0; i < 24 && page.locator(".toast:visible").count() > 0; i++) page.waitForTimeout(250);
        return selectFile() && click(press(button).last(), button) && opened(button);
    }

    public boolean refusedForRights() { return lastToast.toLowerCase().contains("permission"); }

    /** Archives the file of this run; the app asks first because its keeping time has not passed. */
    public String archive() {
        begin();
        if (!selectFile() || !click(press("Archive").last(), "Archive")) return "";
        try { page.locator("[role=alertdialog]:visible button").filter(new Locator.FilterOptions().setHasText("Yes")).last().click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { System.out.println("MRD.archive: no question was asked"); }
        if (!opened("MRD Archive")) return "";
        choose("dsR", "Erroneous Record", "Reason");
        type("dsRm", "Archive " + stamp, "Remark");
        return ok() ? save(dialogButton("OK"), "OK") : "";
    }

    /** Selects the file in the list page and clicks a button below the list. */
    public boolean openFromList(String mrn, String button) {
        begin();
        closeWindow();
        for (int i = 0; i < 24 && page.locator(".toast:visible").count() > 0; i++) page.waitForTimeout(250);
        try {
            Locator tick = page.locator("main .ag-row input[type=checkbox]").first();
            if (!tick.isChecked()) tick.check(new Locator.CheckOptions().setTimeout(8000));
        } catch (Exception e) { problems.add("the file could not be selected in the list"); return false; }
        page.waitForTimeout(400);
        return click(press(button).first(), button) && opened(button);
    }

    /** The records of the table in the open window. */
    public List<String> windowRows() {
        List<String> out = new java.util.ArrayList<>();
        for (int i = 0; i < 12 && out.isEmpty(); i++) {
            page.waitForTimeout(500);
            Object rows = page.evaluate("() => { const d = [...document.querySelectorAll('[role=dialog]')].filter(e => e.offsetWidth).pop(); if (!d) return []; const by = new Map();"
                    + " d.querySelectorAll('.ag-row').forEach(r => { const k = r.getAttribute('row-index'); by.set(k, (by.get(k) || []).concat([...r.querySelectorAll('.ag-cell')].map(c => c.textContent.replace(/\\s+/g,' ').trim()).filter(Boolean))); }); return [...by.values()].map(c => c.join(' | ')); }");
            for (Object r : (List<?>) rows) out.add(String.valueOf(r));
        }
        return out;
    }

    /** The Non Allocated window opens filtered on the patient searched; the filter is cleared to list everybody. */
    public List<String> allNonAllocated() {
        dialog().locator(".ag-floating-filter input:visible").first().fill("");
        page.waitForTimeout(1500);
        return windowRows();
    }

    /** Pending File Return List: the last 1 year, all patients. */
    public String pendingReturns() {
        selectDate(dialog().locator("label").filter(new Locator.FilterOptions().setHasText("Select Date")).locator("input[type=checkbox]").first());
        String dates = enterLastYear("pdFrom", "pdTo");
        page.waitForTimeout(1500);
        return dates;
    }

    public String saveMedicoLegalCase() {
        String docket = "DK" + stamp;
        type("mlc-ps", "Damansara Police Station", "Police Station");
        type("mlc-dk", docket, "Docket No");
        pickDate("mlc-dt", today(), "Date");
        type("mlc-rm", "Automation " + stamp, "Remark");
        try {
            // the case needs a document; a picture of this screen is attached
            page.locator("#mlc-file").setInputFiles(new com.microsoft.playwright.options.FilePayload("mlc" + stamp + ".png", "image/png", page.screenshot()));
            type("mlc-fd", "Document " + stamp, "File Description");
            dialogButton("Add").click(new Locator.ClickOptions().setTimeout(8000));
            dialog().getByText("Document " + stamp).first().waitFor(new Locator.WaitForOptions().setTimeout(15000));
        } catch (Exception e) { System.out.println("MRD.saveMedicoLegalCase: " + e.getMessage()); problems.add("the document could not be attached"); }
        try { dialog().locator("input[type=checkbox]").first().check(new Locator.CheckOptions().setTimeout(5000)); } catch (Exception e) { problems.add("the check list could not be selected"); }
        return ok() ? save(dialogButton("Save"), "Save") : "";
    }

    public String docketNo() {
        for (int i = 0; i < 12 && page.locator("#mlc-dk").inputValue().isEmpty(); i++) page.waitForTimeout(250);
        return page.locator("#mlc-dk").inputValue();
    }

    /** CPT codes and check lists are saved for the file selected in the Allocated tab; the page refreshes itself, which can drop the selection. */
    private boolean openPopupOfFile(String button) {
        for (int attempt = 0; attempt < 4; attempt++) {
            problems.clear();
            click(press("Allocated").first(), "Allocated");
            Locator file = page.locator("main tbody tr").filter(new Locator.FilterOptions().setHasText(tag)).first();
            try {
                // a click on a selected row clears the selection, so only an unselected one is clicked
                for (int i = 0; i < 3 && !String.valueOf(file.getAttribute("class")).contains("sel"); i++) { file.locator("td").nth(1).click(new Locator.ClickOptions().setTimeout(8000)); page.waitForTimeout(400); }
            } catch (Exception e) { problems.add("the allocated file could not be selected"); continue; }
            click(press(button).last(), button);
            String message = "";
            for (int i = 0; i < 16; i++) {
                if (page.locator("[role=dialog]:visible").count() > 0) { page.waitForTimeout(800); return true; }
                if (page.locator(".toast:visible").count() > 0) message = page.locator(".toast:visible").first().innerText().replaceAll("\\s+", " ").trim();
                page.waitForTimeout(250);
            }
            problems.add("the " + button + " window did not open" + (message.isEmpty() ? "" : ". Message shown: \"" + message + "\""));
            System.out.println("MRD.openPopupOfFile attempt " + attempt + ": " + problems + ", row class " + file.getAttribute("class"));
        }
        return false;
    }

    public String saveCptCode() {
        begin();
        if (!openPopupOfFile("CPT Code")) return "";
        firstOf("cpM", "CPT Code");
        page.waitForTimeout(700);
        type("cpO", "Other " + stamp, "Other CPT Code");
        click(dialogButton("Add"), "Add");
        page.waitForTimeout(800);
        return ok() ? savePopup() : "";
    }

    public String saveDeficiency() {
        begin();
        if (!openPopupOfFile("Deficiency Check List")) return "";
        try {
            dialog().locator("input[type=checkbox]").first().check(new Locator.CheckOptions().setTimeout(8000));
            dialog().locator("input[aria-label='Remark']").first().fill("Deficiency " + stamp);
        } catch (Exception e) { problems.add("the check list could not be filled"); return ""; }
        return savePopup();
    }

    public String saveNote() {
        begin();
        click(press("Note").first(), "Note");
        type("meNote", "Note " + stamp, "Note");
        return ok() ? save(press("Add").last(), "Add") : "";
    }

    /** Goes back to the list and searches the file by date, patient and classification tag. */
    public List<String> searchList(String mrn) {
        problems.clear();
        click(press("Back").last(), "Back");
        page.waitForTimeout(2000);
        click(press("All").first(), "All");
        selectDate(page.locator("main label").filter(new Locator.FilterOptions().setHasText("Select Date")).locator("input[type=checkbox]").first());
        lastDates = enterLastYear("mfFrom", "mfTo");
        type("mfMrn", mrn, "MRN");
        type("mfTag", tag, "Classification Tag");
        click(press("Search").last(), "Search");
        page.waitForTimeout(2000);
        return awaitRows(15000);
    }
}
