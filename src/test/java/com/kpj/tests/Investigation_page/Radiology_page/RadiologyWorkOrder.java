package com.kpj.tests.Investigation_page.Radiology_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Investigation &gt; Radiology &gt; <b>Radiology Work Order</b> (/investigation/radiology/work-order).
 *
 * <ol>
 *   <li>List: From / To date (two months), Patient Type All, Search, the orders are listed.</li>
 *   <li>New: MRN, Find; when today's visit is not marked: Yes, Mark Visit (department, sub department, doctor, patient type).</li>
 *   <li>Services: name filter, Search, tick one, Add; the line's Priority and the form's Priority.</li>
 *   <li>Submit, "Do you want to save charges?" Yes, success message; the order is in today's list.</li>
 *   <li>Reschedule: the test of the order made by this run (a pending test of the list when that order is not listed), date from the calendar, remark, Save, success message.</li>
 * </ol>
 *
 * <p>Pin values with {@code -Dmrn=}, {@code -DserviceName=}, {@code -DsubGroup=}, {@code -DrescheduleRemark=}.</p>
 *
 * <p>&#9888; Each run CREATES ONE REAL RADIOLOGY WORK ORDER (and may MARK A REAL VISIT) and RESCHEDULES A REAL TEST.</p>
 */
public class RadiologyWorkOrder extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private static final String ROUTE = "/investigation/radiology/work-order";

    private InventorySteps s;
    private PurchaseUi ui;
    /** The answer of the last request for the tests of the list. */
    private String testsJson = "";

    public RadiologyWorkOrder() { super("Investigation_Radiology_RadiologyWorkOrder"); }

    public static void main(String[] args) {
        RadiologyWorkOrder t = new RadiologyWorkOrder();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Investigation - Radiology - Radiology Work Order", "Investigation > Radiology > Radiology Work Order (" + ROUTE + ")",
                "&#9888; CREATES ONE REAL RADIOLOGY WORK ORDER (and may MARK A REAL VISIT) and RESCHEDULES A REAL TEST.");
        page.onResponse(r -> { if (r.url().endsWith("/work-order/tests")) try { testsJson = r.status() + " " + r.text(); } catch (Exception ignore) { } });
        s.start("Radiology Work Order", ROUTE);

        // ---- list
        s.dates("wo-from", "wo-to", 2);
        s.radio("All").click();
        int orders = search();
        s.check("List: Click Search", "Two months, Patient Type All, Search", "The orders are listed", orders > 0 && s.lastSearch.startsWith("200"),
                chip("Orders") + " order(s), " + chip("Tests") + " test(s); " + s.lastSearch + " " + ui.toastNow() + (orders > 0 ? "; first: " + row(0, 0) : ""));

        // ---- new
        s.clickNew("Click New", "New", ROUTE + "/new", "The New Radiology Work Order form opens");
        String mrn = patient();
        String service = addService(System.getProperty("serviceName", "MRI Brain Test"));
        Locator line = page.locator("main table.tbl tbody select[aria-label^='Priority for']");
        String linePriority = pick(line.first()), formPriority = pick(page.locator("#we-pri"));
        Locator radiologist = page.locator("main table.tbl tbody select[aria-label^='Radiologist for']");
        if (radiologist.count() > 0) addSummary("Radiologist", pick(radiologist.first()));
        s.must("Select the row Priority and the form Priority", "Choose the first priority in both lists", "Both are selected",
                !linePriority.isEmpty() && !formPriority.isEmpty(), "Row: " + linePriority + ", form: " + formPriority);
        String said = s.pressAndRead(ui.button("Submit"));
        s.must("Click Submit and verify the success message", "Submit, answer Yes to \"Do you want to save charges?\"", "Order Saved Successfully", PurchaseUi.isSuccess(said),
                (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);

        // ---- the saved order in the list
        s.open(ROUTE);
        s.dates("wo-from", "wo-to", 0);
        s.radio("All").click();
        page.locator("#wo-sg").selectOption(new SelectOption().setIndex(0));
        page.locator("#wo-res").selectOption(new SelectOption().setIndex(0));
        search();
        int mine = find(0, mrn);
        s.check("The new order is in the list", "Today, all filters on All, Search, MRN " + mrn, "An order of this patient is listed", mine >= 0,
                mine >= 0 ? row(0, mine) : "Not among " + chip("Orders") + " order(s); " + s.lastSearch);

        // ---- reschedule the test of this order; when the list does not show it, a test record of the last two months
        if (mine >= 0) {
            testsJson = "";
            cells(0, mine).first().click();
            for (int i = 0; i < 30 && testsJson.isEmpty(); i++) ui.pause(500);
            ui.pause(1500);
        } else {
            s.dates("wo-from", "wo-to", 2);
            page.locator("#wo-res").selectOption(new SelectOption().setLabel("Pending"));
            search();
        }
        int test = find(1, service);
        if (test < 0) test = find(1, " Test");
        s.must("Reschedule: Select a Test record", mine >= 0 ? "Click the order, then its test" : "The new order is not listed: click a pending test of the last two months", "A test is listed", test >= 0,
                test >= 0 ? row(1, test) : "Not among " + chip("Tests") + " test(s)");
        String orderNo = PurchaseUi.clean(cells(1, test).nth(1).innerText());
        cells(1, test).nth(1).click();   // the first cell is the PACS View button
        ui.pause(800);
        ui.button("Reschedule").click();
        for (int i = 0; i < 20 && !s.dialogOpen(); i++) ui.pause(300);
        s.must("Reschedule: Click Reschedule", "Click Reschedule", "The Reschedule popup opens", s.dialogOpen(), s.dialogOpen() ? PurchaseUi.clean(s.dialog().innerText()) : ui.toastNow());
        LocalDate day = InventorySteps.today();   // the list cannot show a later day
        String remark = System.getProperty("rescheduleRemark", "Auto reschedule remark " + System.currentTimeMillis() % 100000);
        String shown = ui.pickDate("rs-d", day.format(InventorySteps.DAY));
        ui.fill(page.locator("#rs-r"), remark);
        s.must("Reschedule: Pick a date and enter the Remark", "Pick " + day.format(InventorySteps.DAY) + " in the calendar, enter " + remark, "Both are entered",
                shown.equals(day.format(InventorySteps.DAY)) && remark.equals(page.locator("#rs-r").inputValue()), shown + ", " + page.locator("#rs-r").inputValue());
        said = s.pressAndRead(s.dialogButton("Save"));
        s.check("Reschedule: Click Save and verify the success message", "Click Save", "Test Rescheduled Successfully", PurchaseUi.isSuccess(said),
                (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);
        s.dates("wo-from", "wo-to", 0);
        search();
        int moved = find(1, orderNo);
        s.check("Reschedule: The test is listed on the new date", "From / To " + day.format(InventorySteps.DAY) + ", Search", "Order " + orderNo + " is listed", moved >= 0,
                moved >= 0 ? row(1, moved) : orderNo + " is not among " + chip("Tests") + " test(s)");
        addSummary("Order", "MRN " + mrn + ", " + service);
    }

    // ---- list ----------------------------------------------------------------------------------------------------

    /** Clicks Search and waits until both grids are filled; returns the number of orders. */
    private int search() {
        testsJson = "";
        s.clickSearch();
        for (int i = 0; i < 40 && testsJson.isEmpty(); i++) ui.pause(500);
        ui.pause(1000);
        String n = chip("Orders");
        return n.matches("\\d+") ? Integer.parseInt(n) : 0;
    }

    /** The number shown in a counter above the lists. */
    private String chip(String name) {
        Locator c = page.locator("main .chips .chip").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + name + "\\s")));
        return c.count() == 0 ? "" : PurchaseUi.clean(c.first().locator("b").innerText());
    }

    /** The cells of a row; 0 = List Of Order, 1 = Test. A row is split over the fixed and the moving part of the grid. */
    private Locator cells(int grid, int index) { return page.locator("main ag-grid-angular").nth(grid).locator(".ag-row[row-index='" + index + "'] .ag-cell"); }

    private String row(int grid, int index) { return PurchaseUi.clean(String.join(" ", cells(grid, index).allInnerTexts())); }

    private int find(int grid, String text) {
        for (int i = 0; i < 25 && cells(grid, i).count() > 0; i++) if (row(grid, i).toLowerCase().contains(text.toLowerCase())) return i;
        return -1;
    }

    // ---- patient -------------------------------------------------------------------------------------------------

    /** Enters the MRN and marks today's visit when the screen asks for it; returns the MRN that is attached. */
    private String patient() {
        String mrn = System.getProperty("mrn", "1100339263");
        String asked = find(mrn, true);
        if (!s.check("Enter MRN, search, and mark the visit if asked", "MRN " + mrn + ", Find; Yes and Mark Visit when today's visit is not marked", "The patient is on the form", attached(),
                attached() ? banner() + " " + asked : "No patient. " + ui.toastNow() + " " + asked)) {
            List<String> tried = another();
            s.must("Go on with a patient who needs no Mark Visit", "Search Patient: OPD with a visit today, otherwise IPD; Find", "The patient is on the form", attached(),
                    (attached() ? banner() : "No patient could be attached. " + ui.toastNow()) + " | tried " + tried);
        }
        String shown = page.locator("#we-mrn").inputValue();
        return shown.isEmpty() ? mrn : shown;
    }

    /** Attaches the first patient who needs no Mark Visit; returns the ones that were tried. */
    private List<String> another() {
        if (page.locator("#mv-d:visible").count() > 0) { s.dialogButton("Close").click(); ui.pause(900); }
        List<String> tried = new ArrayList<>();
        for (String type : new String[]{"OPD", "IPD"}) {
            if (attached()) break;
            s.radio(type).click();
            ui.pause(600);
            for (String other : listed(type.equals("OPD"))) {
                if (tried.size() >= 8) break;
                tried.add(type + " " + other);
                find(other, false);
                if (attached()) break;
                if (page.locator("#mv-d:visible").count() > 0) { s.dialogButton("Close").click(); ui.pause(900); }
            }
        }
        return tried;
    }

    /** Saves one order with the first two of these services ("sub group/name") for another test of this package; returns the MRN and the services. */
    static List<String> orderFor(InventorySteps steps, com.microsoft.playwright.Page page, String mrn, String... wanted) {
        RadiologyWorkOrder w = new RadiologyWorkOrder();
        w.page = page;
        w.s = steps;
        w.ui = steps.ui;
        return w.order(mrn, wanted);
    }

    private List<String> order(String mrn, String... wanted) {
        List<String> out = new ArrayList<>();
        s.must("[Prepare] Open the New Radiology Work Order form", "Open " + ROUTE + ", New", "The form opens", s.open(ROUTE), page.url());
        s.clickNew("[Prepare] Click New", "New", ROUTE + "/new", "The form opens");
        s.radio("IPD").click();   // an inpatient needs no Mark Visit
        ui.pause(600);
        find(mrn, false);
        List<String> tried = attached() ? List.of() : another();
        s.must("[Prepare] Attach a patient", "IPD, MRN " + mrn + ", Find; another patient when this one is not found", "The patient is on the form", attached(), attached() ? banner() : "No patient. Tried " + tried);
        out.add(page.locator("#we-mrn").inputValue());
        List<String> notes = new ArrayList<>();
        for (String w : wanted) {
            if (out.size() > 2) break;
            String subGroup = w.split("/")[0];
            ui.button("Services").click();
            for (int i = 0; i < 30 && page.locator("#sv-s:visible").count() == 0; i++) ui.pause(400);
            ui.pause(2000);
            page.locator("#sv-s").selectOption(new SelectOption().setLabel(subGroup));
            ui.pause(500);
            String name = w.substring(w.indexOf('/') + 1);   // no name = the first service that is accepted
            services(name);
            int listed = Math.min(s.dialog().locator("tbody input[type=checkbox]").count(), name.isEmpty() ? 14 : 1);
            String said = "No service with this name";
            for (int i = 0; i < listed && s.dialogOpen(); i++) said = tickAndAdd(i);
            boolean added = !s.dialogOpen();
            if (!added) { s.dialogButton("Close").click(); ui.pause(900); }
            if (added) out.add(picked); else notes.add((name.isEmpty() ? "any other" : name) + ": " + said.replaceFirst("; server: .*", ""));
        }
        s.must("[Prepare] Add services", "Services, Sub Group and name, Search, tick, Add: " + String.join(", ", wanted), "At least one service is on the order", out.size() > 1,
                out.subList(1, out.size()) + (notes.isEmpty() ? "" : "; not added: " + notes));
        Locator priorities = page.locator("main table.tbl tbody select[aria-label^='Priority for']");
        for (int i = 0; i < priorities.count(); i++) pick(priorities.nth(i));
        pick(page.locator("#we-pri"));
        String said = s.pressAndRead(ui.button("Submit"));
        s.must("[Prepare] Submit the order", "Priority, Submit, Yes", "Order Saved Successfully", PurchaseUi.isSuccess(said), (said.isEmpty() ? "No message" : said) + "; MRN and services " + out + "; server: " + s.serverSaid);
        return out;
    }

    /** Enters the MRN and clicks Find; a question about today's visit is answered with Yes (and Mark Visit) or No. */
    private String find(String mrn, boolean mark) {
        ui.fill(page.locator("#we-mrn"), mrn);
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(400);
        ui.button("Find").click();
        String asked = "";
        for (int i = 0; i < 50 && !attached() && page.locator("#mv-d:visible").count() == 0; i++) {
            ui.pause(400);
            Locator yes = ui.confirmYes();
            if (yes.count() > 0) {
                Locator popup = yes.locator("xpath=ancestor::*[@role='dialog' or @role='alertdialog'][1]");
                asked = PurchaseUi.clean(popup.innerText());
                if (!mark) { popup.locator("button:text-is('No')").click(); ui.pause(800); return asked; }
                yes.click();
                ui.pause(1000);
            } else if (!ui.toastNow().isEmpty()) break;
        }
        return mark && page.locator("#mv-d:visible").count() > 0 ? "Asked: " + asked + " | " + markVisit() : asked;
    }

    /** The MRNs of the Search Patient popup: patients with a visit today, or all it lists. */
    private List<String> listed(boolean today) {
        List<String> out = new ArrayList<>();
        ui.button("Search Patient").click();
        for (int i = 0; i < 25 && !s.dialogOpen(); i++) ui.pause(400);
        ui.pause(1500);
        if (!s.dialogOpen()) return out;
        Locator visit = page.locator("#ps-visit-on:visible");
        if (today && visit.count() > 0 && !visit.first().isChecked()) { visit.first().click(); ui.pause(700); }
        s.dialogButton("Search").click();
        Locator hits = s.dialog().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("td:nth-child(3)")));
        for (int i = 0; i < 40 && hits.count() == 0; i++) ui.pause(500);
        for (String line : hits.allInnerTexts()) {
            java.util.regex.Matcher m = Pattern.compile("PRN-\\d+-\\d+|\\b\\d{9,12}\\b").matcher(line);
            if (m.find()) out.add(m.group());
        }
        System.out.println("[" + testId + "] Search Patient" + (today ? ", visit today" : "") + ": " + out.size() + " listed; " + (hits.count() == 0 ? PurchaseUi.clean(s.dialog().innerText()) : PurchaseUi.clean(hits.first().innerText())));
        s.dialogButton("Close").click();
        ui.pause(900);
        return out;
    }

    private boolean attached() { return page.locator("main .banner:visible").count() > 0; }

    private String banner() { return PurchaseUi.clean(page.locator("main .banner").first().innerText()); }

    /** Fills the lists of the Mark Visit popup that are still empty and clicks Mark Visit. */
    private String markVisit() {
        ui.pause(3000);   // the previous visit is filled in first
        List<String> filled = new ArrayList<>();
        Locator department = page.locator("#mv-d"), sub = page.locator("#mv-s"), doctor = page.locator("#mv-doc");
        List<String> locked = openDoctor(page);
        pick(department);
        pick(sub);
        waitFor(doctor);
        filled.add("Department " + chosen(department));
        filled.add("Sub Dept " + chosen(sub));
        String name = pick(doctor);
        filled.add("Doctor " + (name.isEmpty() ? "(empty: " + real(doctor) + " doctors in the list, the list is " + (doctor.isEnabled() ? "enabled" : "DISABLED") + ")" : name));
        ui.pause(1500);
        filled.add("Visit Type " + pick(page.locator("#mv-vt")));
        filled.add("Patient Type " + pick(page.locator("#mv-ps")));
        String said = press(s.dialogButton("Mark Visit"));
        return String.join(", ", filled) + (locked.isEmpty() ? "" : "; Doctor is locked in " + locked) + "; " + said;
    }

    /** Doctor is locked in departments without visit types: takes the first department where it can be chosen; returns the ones passed over. */
    static List<String> openDoctor(com.microsoft.playwright.Page page) {
        Locator department = page.locator("#mv-d"), doctor = page.locator("#mv-doc");
        List<String> locked = new ArrayList<>();
        String js = "e => e.selectedIndex < 0 ? '' : e.options[e.selectedIndex].text.trim()";
        for (int i = 1; i < department.locator("option").count() && !(doctor.isEnabled() && doctor.locator("option").count() > 1); i++) {
            String name = String.valueOf(department.evaluate(js));
            if (doctor.locator("option").count() > 1 && !name.isEmpty() && !locked.contains(name)) locked.add(name);
            department.selectOption(new SelectOption().setIndex(i));
            page.waitForTimeout(1500);
        }
        return locked;
    }

    /** Mark Visit shows no message when it works: the popup closes and the patient is on the form. */
    private String press(Locator button) {
        List<String> server = new java.util.concurrent.CopyOnWriteArrayList<>();
        java.util.function.Consumer<com.microsoft.playwright.Response> listen = r -> {
            if (r.url().contains("mark-visit") || r.status() >= 400) try { server.add(r.status() + " " + r.url().replaceFirst("^https?://[^/]+", "") + " " + PurchaseUi.clean(r.text())); } catch (Exception ignore) { } };
        page.onResponse(listen);
        String said = "";
        button.click();
        for (int i = 0; i < 60 && !attached() && said.isEmpty(); i++) { ui.pause(500); said = ui.toastNow(); }
        page.offResponse(listen);
        return (attached() ? "visit marked" : "NOT marked: " + said) + "; server: " + server;
    }

    // ---- services and native lists ---------------------------------------------------------------------------------

    /** Adds the first service that the popup lets through; returns its name. */
    private String addService(String name) {
        ui.button("Services").click();
        for (int i = 0; i < 30 && page.locator("#sv-n:visible").count() == 0; i++) ui.pause(400);
        s.must("Open Services", "Click Services", "The Services popup opens", page.locator("#sv-n:visible").count() > 0, page.locator("#sv-n:visible").count() > 0 ? "Popup open" : ui.toastNow());
        ui.pause(2000);
        Locator ticks = s.dialog().locator("tbody input[type=checkbox]"), sub = page.locator("#sv-s");
        String subGroup = System.getProperty("subGroup", "MRI");
        services(name);
        int byName = ticks.count();
        if (byName == 0) {
            sub.selectOption(new SelectOption().setLabel(subGroup));
            ui.pause(500);
            services(name);
        }
        int bySubGroup = ticks.count();
        s.check("Search the service by its name", "Name " + name + ", no Sub Group, Search", "The service is listed", byName > 0,
                byName + " service(s) without a Sub Group" + (byName == 0 ? "; " + bySubGroup + " with Sub Group " + subGroup : ""));
        s.must("Search the service with its Sub Group", "Name " + name + ", Sub Group " + chosen(sub) + ", Search", "Services are listed", bySubGroup > 0, bySubGroup + " service(s) " + ui.toastNow());
        String said = tickAndAdd(0);
        String service = picked;
        if (s.dialogOpen()) {   // refused: any other service of the sub group
            s.check("Add a service that this patient already has today", "Tick " + service + ", Add", "It is added, or the message says that it is already ordered", !said.contains("already rejected"), said);
            services("");
            int listed = ticks.count();
            for (int i = 0; i < Math.min(listed, 12) && s.dialogOpen(); i++) { said = tickAndAdd(i); service = picked; }
        }
        ui.pause(800);
        Locator lines = page.locator("main table.tbl tbody tr").filter(new Locator.FilterOptions().setHasText(service.split(" ")[0]));
        s.must("Tick a service and click Add", "Tick " + service + ", Add", "The service is listed on the order", !s.dialogOpen() && lines.count() > 0,
                !s.dialogOpen() && lines.count() > 0 ? PurchaseUi.clean(lines.first().locator("td").nth(1).innerText()) + "; " + banner() : "Not on the order. " + said);
        // the test is listed without the code in front of its name
        return service.replaceFirst("^\\S+\\s+(-\\s+)?", "");
    }

    private String picked = "";

    /** Ticks only the service at this place, clicks Add and returns the refusal, "" when the popup closed. */
    private String tickAndAdd(int index) {
        Locator boxes = s.dialog().locator("tbody input[type=checkbox]");
        for (int i = 0; i < boxes.count(); i++) if (i != index && boxes.nth(i).isChecked()) boxes.nth(i).click();
        Locator row = s.dialog().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[type=checkbox]"))).nth(index);
        picked = PurchaseUi.clean(row.locator("td").nth(2).innerText());
        if (!boxes.nth(index).isChecked()) boxes.nth(index).click();
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(400);   // an older message must not be read as this one's
        List<String> server = new java.util.concurrent.CopyOnWriteArrayList<>();
        java.util.function.Consumer<com.microsoft.playwright.Response> listen = r -> {
            if (r.url().contains("/reject-check")) try { server.add(r.status() + " " + PurchaseUi.clean(r.text())); } catch (Exception ignore) { } };
        page.onResponse(listen);
        s.dialogButton("Add").click();
        String said = "";
        for (int i = 0; i < 30 && s.dialogOpen() && said.isEmpty(); i++) { ui.pause(400); said = ui.toastNow(); }
        page.offResponse(listen);
        return s.dialogOpen() ? said + "; server: " + server : "";
    }

    /** Searches the Services popup and waits for the server's answer. */
    private void services(String name) {
        ui.fill(page.locator("#sv-n"), name);
        try { page.waitForResponse(r -> r.url().endsWith("/services/search"), () -> s.dialogButton("Search").click()); }
        catch (com.microsoft.playwright.PlaywrightException e) { System.out.println("[" + testId + "] services: " + PurchaseUi.firstLine(e)); }
        ui.pause(1500);
    }

    private void waitFor(Locator list) { for (int i = 0; i < 5 && real(list) == 0; i++) ui.pause(400); }

    private static int real(Locator list) { return Math.max(0, list.locator("option").count() - 1); }

    private static String chosen(Locator list) {
        String text = String.valueOf(list.evaluate("e => e.selectedIndex < 0 ? '' : e.options[e.selectedIndex].text.trim()"));
        return text.equalsIgnoreCase("Select") ? "" : text;
    }

    /** Keeps the value a list already shows, otherwise chooses its first real option; "" when it has none. */
    private String pick(Locator list) {
        for (int i = 0; i < 12 && real(list) == 0; i++) ui.pause(400);
        if (chosen(list).isEmpty() && real(list) > 0 && list.isEnabled()) { list.selectOption(new SelectOption().setIndex(1)); ui.pause(600); }
        return chosen(list);
    }
}
