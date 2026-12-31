package com.kpj.tests.Billing_page;

import com.google.gson.JsonObject;
import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.tests.BillingFlow;

import java.util.List;

import static com.kpj.pages.Billing_page.BillingPageScreen.of;

/**
 * Billing &gt; Miscellaneous &gt; Miscellaneous Income of the redesigned nHIS UI: search and filters, the messages, Save, Print, Clear and Delete.
 * SAVES one income of 1.00 on every run and deletes that same record again; no other record is changed.
 */
public class MiscellaneousIncome extends BillingFlow {

    private com.kpj.pages.Billing_page.MiscellaneousIncome mi;
    private String name = "", bill = "", head = "", department = "";
    private int before;

    public MiscellaneousIncome() { super("Billing_Miscellaneous income"); }

    public static void main(String[] args) {
        MiscellaneousIncome t = new MiscellaneousIncome();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Billing - Miscellaneous income", "Billing > Miscellaneous > Miscellaneous Income", "Search the income, check the messages, save an income, check that it is stored, filter, print, and delete the same income again.");
        mi = new com.kpj.pages.Billing_page.MiscellaneousIncome(page);
        if (!start(mi)) return;
        mi.guardSaves("misc-income", "grid|setup|print");
        name = "Test income " + mi.stamp;
        action("search", () -> {
            List<JsonObject> list = year();
            before = list.size();
            result("Search", "Enter a date range of 1 year and click Search", "The income of the year is listed", mi.ok() && mi.number("Income (\\d+)") == before && (before > 0 || mi.lastToast.toLowerCase().contains("no record")), before + " record(s). First: " + first(mi.rows()), "The number of records on the screen is different, or the list is empty without a message.");
        });
        action("messages", () -> {
            refused("Save", "Save an empty form", "Click Save with nothing entered", "A message asks for the missing details", "The empty income is sent to be saved.");
            mi.enter("mi-name", name, "Name");
            refused("Save", "Save without account head, department and amount", "Enter only the name and click Save", "A message asks for the missing details", "The income is sent to be saved with amount 0 and without an account head and a department.");
            mi.enter("mi-amt", "-5", "Amount");
            fillLists();
            refused("Save", "Save a negative amount", "Enter the amount -5 with all other details and click Save", "A message says that the amount is not valid", "An income of -5.00 is sent to be saved.");
        });
        action("clear", () -> {
            mi.tap("Clear");
            page.waitForTimeout(900);
            result("Clear", "Click Clear", "The form is empty", mi.value("mi-name").isEmpty() && mi.value("mi-amt").matches("|0|0\\.00") && mi.value("mi-rem").isEmpty(), "Name, Amount and Remark are empty", "Name shows \"" + mi.value("mi-name") + "\", Amount \"" + mi.value("mi-amt") + "\".");
        });
        action("save", this::save);
        if (!bill.isEmpty()) {
            action("filters", this::filters);
            action("dates", this::year);
            report("Print", "Enter a date range of 1 year and click Print", "The report is produced with the income on it", name, () -> mi.button("Print"));
            action("delete", this::delete);
        }
        summary();
    }

    private List<JsonObject> year() {
        mi.lastYear("mi-from", "mi-to");
        return mi.income();
    }

    private void fillLists() {
        head = mi.option("mi-ah", "", "Account head");
        department = mi.option("mi-dep", "ACCIDENT & EMERGENCY", "Department");
    }

    private void save() {
        mi.fresh();
        mi.enter("mi-name", name, "Name");
        fillLists();
        String counter = mi.option("mi-cc", "IT DEPARTMENT 02", "Cash counter"); // Clear also empties the cash counter
        mi.enter("mi-amt", "1", "Amount");
        mi.enter("mi-rem", "Automation " + mi.stamp, "Remark");
        String next = mi.value("mi-bill");
        if (!result("Enter the income", "Enter name, account head, department, amount and remark", "All details are entered", mi.ok() && mi.value("mi-name").equals(name), next + ": " + name + ", " + head + ", " + department + ", " + counter + ", 1.00", "Not all details could be entered.")) return;
        mi.letSave = true;
        try { mi.tapAndWait("Save", 20000); } finally { mi.letSave = false; }
        System.out.println("MiscellaneousIncome: sent " + mi.sent);
        if (!saved(mi, "Save - verify success toast message", "Click Save and read the message shown")) return;
        JsonObject stored = find(year());
        if (stored != null) bill = of(stored, "receiptno");
        result("Save - verify entered data is stored", "Search again with a date range of 1 year", "The income is listed with the entered name and amount", stored != null && Double.parseDouble(of(stored, "amount")) == 1, stored == null ? "" : "Stored: " + bill + " | " + name + " | " + of(stored, "amount") + " | " + of(stored, "remark"), stored == null ? "The income \"" + name + "\" is not listed." : "The amount is " + of(stored, "amount") + " instead of 1.00.");
    }

    private JsonObject find(List<JsonObject> list) { return list.stream().filter(o -> of(o, "name").equals(name)).findFirst().orElse(null); }

    private void filters() {
        List<JsonObject> all = year();
        mi.fresh();
        String chosen = mi.option("mi-sah", head, "Account head");
        boolean ok = mi.ok();
        List<JsonObject> list = mi.income();
        String id = of(find(all), "accountheadid");
        result("Filter by Account head", "Select the account head " + head + " and click Search", "Only the income of this account head is listed, with the new one", ok && find(list) != null && list.stream().allMatch(o -> of(o, "accountheadid").equals(id)), chosen + ": " + list.size() + " of " + all.size() + " record(s)", find(list) == null ? "The new income is not listed." : "Income of another account head is listed too.");
        String dep = mi.option("mi-sdep", department, "Department");
        ok = mi.ok();
        list = mi.income();
        result("Filter by Department", "Also select the department " + department + " and click Search", "The new income is listed", ok && find(list) != null && !mi.request.contains("\"departmentId\":0"), dep + ": " + list.size() + " record(s)", "The new income was saved for this department, but it is not listed.");
        reopen();
    }

    private void delete() {
        List<JsonObject> list = year();
        if (find(list) == null) { result("Delete", "Search the new income", "The new income is listed", false, "", "The income " + bill + " is not listed any more."); return; }
        boolean asks = mi.rowWindow("Delete " + bill, name);
        result("Delete - question", "Click Delete on " + bill, "A question asks to confirm", asks, "Question shown: \"" + BillingPageScreen.cut(mi.windowText(), 150) + "\"", "No question is shown.");
        if (!asks) return;
        mi.closeWindowWith("(No|Cancel)");
        result("Delete - answer Cancel", "Click Cancel and search again", "The income is still listed", find(year()) != null, bill + " is still listed", "The income is gone although Cancel was clicked.");
        if (!mi.rowWindow("Delete " + bill, name)) { result("Delete", "Click Delete again", "The question is shown", false, "", "No question is shown."); return; }
        mi.fresh();
        mi.letSave = true;
        try { mi.saveWindow("(Yes|Yes, delete|Delete|OK|Ok)"); } finally { mi.letSave = false; }
        saved(mi, "Delete - verify success toast message", "Click Delete on " + bill + ", click Delete in the question and read the message shown");
        List<JsonObject> after = year();
        result("Delete - verify the income is gone", "Search again with a date range of 1 year", "Only the income of this test is gone", find(after) == null && after.size() == before, bill + " is not listed any more; " + after.size() + " record(s) as before", find(after) != null ? "The income " + bill + " is still listed." : after.size() + " record(s) are listed, but there were " + before + " before this test.");
    }
}
