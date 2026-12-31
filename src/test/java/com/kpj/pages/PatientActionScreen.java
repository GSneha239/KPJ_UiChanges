package com.kpj.pages;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FilePayload;
import com.microsoft.playwright.options.SelectOption;

import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;

/** A patient list (Queue Management, Occupancy List) with the buttons below it that work on the selected patient. */
public class PatientActionScreen extends VisitListScreen {

    /** Six digits that make the texts of this run unique. */
    public final String stamp = String.valueOf(System.currentTimeMillis() / 1000 % 1000000);
    private final String nameColumn;
    public String mrn = "";

    public PatientActionScreen(Page page, String name, String path, String prefix, String nameColumn) {
        this(page, "Ancillary Services", "MRD", name, path, prefix, nameColumn);
    }

    public PatientActionScreen(Page page, String module, String group, String name, String path, String prefix, String nameColumn) {
        super(page, module, group, name, path, prefix);
        this.nameColumn = nameColumn;
    }

    /** The open window; empty boxes the page keeps ready and calendars are not windows. */
    @Override
    protected Locator dialog() {
        return page.locator("[role=dialog]:visible:not([aria-label='Choose Date']), [role=alertdialog]:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("\\S"))).last();
    }

    // ---- the list ------------------------------------------------------------------------------

    /** Clicks a tab above the list (All Patients, Discharged ...) and searches; the number of patients shown, -1 when the list did not answer. */
    public int openTab(String tab) {
        begin();
        for (int i = 0; i < 20 && message().count() > 0; i++) page.waitForTimeout(250);
        if (!click(press(tab).first(), tab) || !click(press("Search").last(), "Search")) return -1;
        page.waitForTimeout(2500);
        for (int i = 0; i < 40; i++) {
            int rows = tableRows().size();
            if (rows > 0) return rows;
            if (page.locator("main").innerText().contains("No Records Found") || message().count() > 0) return 0;
            page.waitForTimeout(500);
        }
        return -1;
    }

    /** Lists the patient of this test only. */
    public String showPatient(String mrn) {
        this.mrn = mrn;
        List<String> rows = searchByMrn(mrn);
        return rows.isEmpty() || !column("MRN").stream().allMatch(mrn::equals) ? "" : rows.get(0);
    }

    /** Selects the patient; the list refreshes itself, which can drop the selection. Only the patient of this test is ever selected. */
    public boolean selectPatient() {
        for (int attempt = 0; attempt < 5; attempt++) {
            try {
                if (column("MRN").isEmpty()) showPatient(mrn);
                if (!column("MRN").stream().allMatch(mrn::equals)) { problems.add("the list shows other patients"); return false; }
                if (page.locator(".ag-row-selected").count() > 0) return true;
                page.locator(".ag-row[row-index='0'] .ag-cell[col-id='" + nameColumn + "']").first().click(new Locator.ClickOptions().setTimeout(8000));
                page.waitForTimeout(700);
                if (page.locator(".ag-row-selected").count() > 0) return true;
            } catch (Exception e) { System.out.println("PatientActionScreen.selectPatient: " + e.getMessage()); page.waitForTimeout(1000); }
        }
        problems.add("the patient could not be selected in the list");
        return false;
    }

    /** The button below the list. */
    private Locator action(String text) { return page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + text + "\\s*\\d*\\s*$"))).last(); }

    public boolean enabled(String button) { return selectPatient() && action(button).isEnabled(); }

    /** Selects the patient and clicks the button; true when a window opened. A message shown instead is kept in lastToast. */
    public boolean openWindow(String button) {
        begin();
        for (int i = 0; i < 40 && message().count() > 0; i++) page.waitForTimeout(250);
        if (!selectPatient()) return false;
        if (action(button).isDisabled()) { problems.add("the " + button + " button is disabled for this patient"); return false; }
        if (!click(action(button), button)) return false;
        for (int i = 0; i < 40; i++) {
            if (dialog().count() > 0) { page.waitForTimeout(1500); return true; }
            if (message().count() > 0) { readMessage(); return false; }
            page.waitForTimeout(250);
        }
        problems.add("no window and no message appeared after clicking " + button);
        return false;
    }

    private void readMessage() {
        try { lastToast = message().innerText().replaceAll("\\s+", " ").trim(); toastPng = page.screenshot(); } catch (Exception e) { System.out.println("PatientActionScreen.readMessage: " + e.getMessage()); }
    }

    /** Clicks a button that opens another screen; the address it opened, "" when it stayed. */
    public String openScreen(String button) {
        begin();
        String before = page.url();
        if (!selectPatient() || !click(action(button), button)) return "";
        for (int i = 0; i < 40 && page.url().equals(before); i++) page.waitForTimeout(250);
        page.waitForTimeout(3000);
        return page.url().equals(before) ? "" : page.url();
    }

    /** Clicks a button that opens a new browser tab. */
    public Page openNewTab(String button) {
        begin();
        for (int i = 0; i < 40 && message().count() > 0; i++) page.waitForTimeout(250);
        if (!selectPatient()) return null;
        try {
            Page tab = page.waitForPopup(new Page.WaitForPopupOptions().setTimeout(15000), () -> action(button).click());
            try { tab.waitForLoadState(com.microsoft.playwright.options.LoadState.LOAD, new Page.WaitForLoadStateOptions().setTimeout(30000)); } catch (Exception e) { System.out.println("openNewTab " + button + ": " + e.getMessage()); }
            tab.waitForTimeout(4000);
            return tab;
        } catch (Exception e) {
            if (message().count() > 0) readMessage();
            problems.add("no new tab opened after clicking " + button);
            return null;
        }
    }

    /** Clicks a button that downloads a file; its name. */
    public String download(String button) {
        begin();
        if (!selectPatient()) return "";
        try {
            Download file = page.waitForDownload(new Page.WaitForDownloadOptions().setTimeout(30000), () -> action(button).click());
            return file.suggestedFilename() + " (" + java.nio.file.Files.size(file.path()) + " bytes)";
        } catch (Exception e) {
            if (message().count() > 0) readMessage();
            problems.add("no file was downloaded after clicking " + button);
            return "";
        }
    }

    // ---- the window ----------------------------------------------------------------------------

    public String windowText() {
        try { return dialog().innerText().replaceAll("\\s+", " ").trim(); } catch (Exception e) { return ""; }
    }

    public String windowTitle() {
        try { return dialog().locator("h1, h2, h3, .p-dialog-title").first().innerText(new Locator.InnerTextOptions().setTimeout(3000)).trim(); } catch (Exception e) { return ""; }
    }

    /** The rows of the tables in the window that hold this text. */
    public String windowRow(String text) {
        for (int i = 0; i < 16; i++) {
            Locator row = dialog().locator("tr, .ag-row").filter(new Locator.FilterOptions().setHasText(text));
            if (row.count() > 0) return row.first().innerText().replaceAll("\\s+", " ").trim();
            page.waitForTimeout(500);
        }
        return "";
    }

    public int windowRows() { return dialog().locator("tbody tr").count(); }

    /** Gives the screen time after a save, and lists the patient again if the list is empty. */
    public void settle() {
        page.waitForTimeout(4000);
        page.waitForLoadState();
        try { page.locator("#" + prefix + "-mrn").waitFor(new Locator.WaitForOptions().setTimeout(20000)); } catch (Exception e) { System.out.println("PatientActionScreen.settle: " + e.getMessage()); }
        page.waitForTimeout(1500);
        if (dialog().count() == 0 && !column("MRN").contains(mrn)) { enterDates(); showPatient(mrn); }
    }

    public void closeWindow() {
        for (int i = 0; i < 5 && dialog().count() > 0; i++) {
            Locator close = dialog().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*(Close|Cancel|No)\\s*$")));
            try { if (close.count() > 0) close.last().click(new Locator.ClickOptions().setTimeout(5000)); else page.keyboard().press("Escape"); }
            catch (Exception e) { page.keyboard().press("Escape"); }
            page.waitForTimeout(700);
        }
    }

    /** The button at the bottom of the window; a section inside the window can have one with the same name. */
    @Override
    protected Locator dialogButton(String text) {
        return dialog().locator("button:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + text + "\\s*$"))).last();
    }

    public String saveWindow(String button) {
        if (!ok()) return "";
        if (dialogButton(button).count() == 0) { problems.add("the window has no " + button + " button"); return ""; }
        if (dialogButton(button).isDisabled()) { problems.add("the " + button + " button is disabled"); return ""; }
        return save(dialogButton(button), button);
    }

    /** Clicks a button of the open screen and waits for its window. */
    public boolean pressOnScreen(String button) {
        begin();
        for (int i = 0; i < 40 && message().count() > 0; i++) page.waitForTimeout(250);
        if (!click(press(button).last(), button)) return false;
        for (int i = 0; i < 40 && dialog().count() == 0; i++) page.waitForTimeout(250);
        page.waitForTimeout(1000);
        return dialog().count() > 0;
    }

    /** Saves the open screen, answers its question with Yes or OK and reads the message. */
    public String saveOnScreen(String button) {
        begin();
        for (int i = 0; i < 40 && message().count() > 0; i++) page.waitForTimeout(250);
        if (!click(press(button).last(), button)) return "";
        for (int i = 0; i < 80; i++) {
            if (message().count() > 0) { readMessage(); return lastToast; }
            Locator yes = dialog().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*(Yes|OK|Save|Update)\\s*$")));
            if (dialog().count() > 0 && yes.count() > 0) { try { yes.last().click(new Locator.ClickOptions().setTimeout(5000)); } catch (Exception e) { System.out.println("saveOnScreen: " + e.getMessage()); } page.waitForTimeout(500); }
            page.waitForTimeout(250);
        }
        problems.add("no message appeared after clicking " + button);
        return "";
    }

    public boolean pressInWindow(String button) {
        boolean done = click(dialogButton(button), button);
        page.waitForTimeout(1200);
        return done;
    }

    public void enter(String id, String value, String what) { type(id, value, what); }

    public String enterDate(String id, LocalDate date, String what) { return pickDate(id, date, what); }

    public LocalDate now() { return today(); }

    /** Searches the consent forms of the last 1 year; the title of the list with the number of records. */
    public String searchConsents(String fromId, String toId) {
        String dates = enterLastYear(fromId, toId);
        pressInWindow("Search");
        page.waitForTimeout(1500);
        return dates + ": " + windowText().replaceAll("(?s).*(Consent/Forms List \\d+ Records?).*", "$1");
    }

    /** Selects the first value that matches (any real one for ""); the value selected. */
    public String pick(String id, String regex, String what) {
        Locator box = page.locator("#" + id);
        Pattern wanted = Pattern.compile(regex.isEmpty() ? "." : regex, Pattern.CASE_INSENSITIVE);
        for (int i = 0; i < 24; i++) {
            List<String> names = box.locator("option").allInnerTexts();
            for (int k = 0; k < names.size(); k++) {
                String n = names.get(k).trim();
                if (n.isEmpty() || n.matches("(?i)-*\\s*(select|favourite).*") || !wanted.matcher(n).find()) continue;
                try { box.selectOption(new SelectOption().setIndex(k), new Locator.SelectOptionOptions().setTimeout(5000)); page.waitForTimeout(800); return n; }
                catch (Exception e) { problems.add(what + " \"" + n + "\" could not be selected"); return ""; }
            }
            page.waitForTimeout(500);
        }
        problems.add(what + " has no value to select");
        return "";
    }

    public String selected(String id) {
        try { return String.valueOf(page.locator("#" + id).evaluate("e => e.tagName === 'SELECT' ? (e.options[e.selectedIndex]?.text || '') : e.value")).trim(); } catch (Exception e) { return ""; }
    }

    /** Waits until a list has a value selected; "" when it stays on --Select--. */
    public String waitSelected(String id, int seconds) {
        for (int i = 0; i < seconds * 2; i++) {
            String now = selected(id);
            if (!now.isEmpty() && !now.matches("(?i)-*\\s*select.*")) return now;
            page.waitForTimeout(500);
        }
        return "";
    }

    /** Waits for a value the window loads after it opens. */
    public String shown(String id, String expected) {
        for (int i = 0; i < 16 && !selected(id).contains(expected); i++) page.waitForTimeout(500);
        return selected(id);
    }

    public Locator inWindow(String css) { return dialog().locator(css); }

    /** Attaches a picture as the signature of the patient; the picture is saved at once. */
    public String attachSignature() {
        begin();
        for (int i = 0; i < 40 && message().count() > 0; i++) page.waitForTimeout(250);
        if (!selectPatient()) return "";
        try {
            java.nio.file.Path picture = java.nio.file.Files.createTempFile("signature", ".png");
            action("Attach Signature").screenshot(new Locator.ScreenshotOptions().setPath(picture));
            page.waitForFileChooser(new Page.WaitForFileChooserOptions().setTimeout(10000), () -> action("Attach Signature").click()).setFiles(picture);
            message().waitFor(new Locator.WaitForOptions().setTimeout(20000));
            readMessage();
            java.nio.file.Files.deleteIfExists(picture);
        } catch (Exception e) { System.out.println("PatientActionScreen.attachSignature: " + e.getMessage()); problems.add("no message appeared after the picture was attached"); }
        return lastToast;
    }

    public FilePayload document(String name) { return new FilePayload(name + stamp + ".png", "image/png", page.screenshot()); }

    // ---- windows both lists have -----------------------------------------------------------------

    public String fillTask() {
        String task = "Automation task " + stamp;
        type("pr-text", task, "Patient Task");
        pressInWindow("Add");
        if (windowRow(task).isEmpty()) problems.add("the task was not added to the table");
        return "Patient Task " + task;
    }

    public String fillApprovedAmount() { return fillApprovedAmount(""); }

    /** The amount for this payor, or for the first payor of the list for "". */
    public String fillApprovedAmount(String wantedPayor) {
        String payor = pick("ca-payor", wantedPayor, "Payor");
        type("ca-amt", "100", "GL Approved Amount");
        type("ca-ref", "GL" + stamp, "GL Reference No.");
        String status = pick("ca-status", "GL Approved", "Payor Status");
        type("ca-rmk", "Automation " + stamp, "Remark");
        pressInWindow("Add");
        if (windowRow("GL" + stamp).isEmpty()) problems.add("the amount was not added to the table");
        return "Payor " + payor + ", GL Approved Amount 100, GL Reference No. GL" + stamp + ", Payor Status " + status + ", Remark Automation " + stamp;
    }

    public String fillLegalCase() {
        String docket = "DK" + stamp;
        type("mlc-ps", "Damansara Police Station", "Police Station");
        type("mlc-dk", docket, "Docket No");
        String date = pickDate("mlc-dt", today(), "Date");
        type("mlc-rm", "Automation " + stamp, "Remark");
        try {
            page.locator("#mlc-file").setInputFiles(document("mlc"));
            type("mlc-fd", "Document " + stamp, "File Description");
            pressInWindow("Add");
            dialog().getByText("Document " + stamp).first().waitFor(new Locator.WaitForOptions().setTimeout(15000));
        } catch (Exception e) { problems.add("the document could not be attached"); }
        try { dialog().locator("input[type=checkbox]").first().check(new Locator.CheckOptions().setTimeout(5000)); } catch (Exception e) { problems.add("the check list could not be selected"); }
        return "Police Station Damansara Police Station, Docket No " + docket + ", Date " + date + ", Document " + stamp + " attached, first check list item selected";
    }

    /** Answers "File is not generated for patient" with Yes and fills the details of the new file. */
    public String fillNewFile() {
        String type = pick("md-ft", "Discharge", "File Type");
        type("md-tag", "Automation file " + stamp, "Classification Tag");
        String place = pick("md-loc", "", "Allocation Location") + " / " + pick("md-rack", "Rack 1", "Rack") + " / " + pick("md-row", "", "Row");
        return "File Type " + type + ", Classification Tag Automation file " + stamp + ", Location " + place;
    }

    /** The id of a field of the open window; the same window has other ids on each list. */
    private String field(String ending) {
        Locator field = dialog().locator("[id$='-" + ending + "']").first();
        try { return field.getAttribute("id", new Locator.GetAttributeOptions().setTimeout(8000)); } catch (Exception e) { return "missing-" + ending; }
    }

    private String department(String id) {
        String now = waitSelected(id, 3);
        return now.isEmpty() ? pick(id, "", "From Department") : now;
    }

    public String fillFileRequest() {
        String from = department(field("from")), reason = pick(field("for"), "", "Requested For");
        type(field("rem"), "Automation request " + stamp, "Remark/Reason");
        return "From Department " + from + ", To Department " + selected(field("to")) + ", Requested For " + reason + ", Remark Automation request " + stamp;
    }

    public String fillFileReturn() {
        String from = department(field("from"));
        type(field("rem"), "Automation return " + stamp, "Remark");
        return "From Department " + from + ", To Department " + selected(field("to")) + ", Remark Automation return " + stamp;
    }
}
