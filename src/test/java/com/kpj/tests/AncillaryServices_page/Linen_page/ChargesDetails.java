package com.kpj.tests.AncillaryServices_page.Linen_page;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Linen Item Master, Charges Details tab, on L2. Save is clicked when saving is allowed; Modify is never clicked. */
public class ChargesDetails extends LinenTestBase {

    public ChargesDetails() { super("LinenItemMaster_ChargesDetails"); }

    public static void main(String[] args) { new ChargesDetails().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Linen Item Master - Charges Details", "Ancillary Services > Linen > Linen Item Master > Charges Details",
                "Category selection, charges added and listed, then Save.");
        com.kpj.pages.AncillaryServices_page.Linen_page.ChargesDetails cd = new com.kpj.pages.AncillaryServices_page.Linen_page.ChargesDetails(page);
        if (!open(cd, "Linen Item Master List")) return;
        check("T1.1 Open Linen Item Master", "Click Ancillary Services -> Linen -> Linen Item Master", "Linen Item Master list with an Add button",
                cd.hasButton("Add"), "Grid columns " + cd.headers(0) + ", " + cd.rowCount(0) + " item(s)");
        String item = cd.openFirstItem(), mode = "existing item '" + item + "' (Edit)";
        if (item.isEmpty()) { mode = "new item form (Add) - the list has no Linen Items"; cd.press("Add"); }
        if (!check("T1.2 Open Charges Details tab", "Open the " + mode + ", then click the 'Charges Details' tab",
                "Charges Details tab active with the 'Charges Details' panel", cd.openChargesTab(), "URL " + cd.route())) return;

        List<String> headers = cd.columns();
        List<String[]> initial = cd.charges();
        check("T4.1 Charges list columns & records", "Read the Charges Details table", "Columns: View | Category | Charges; records listed",
                String.join("|", headers).equalsIgnoreCase("View|Category|Charges"), "Columns " + headers + "; " + initial.size() + " record(s)");
        List<String> options = new ArrayList<>(cd.options("Category"));
        options.removeIf(o -> o.matches("-\\s*Select\\s*-"));
        boolean fields = cd.shown("Charges");
        if (options.isEmpty() && fields)
            not("SKIPPED", "T2.1 Category field & options", "Check the Category dropdown and list its options", "Category lists the Linen Categories", "no option is offered");
        else check("T2.1 Category field & options", "Check the Category dropdown and list its options", "Category (and Charges) fields displayed; Category lists the Linen Categories",
                fields, options.size() + " option(s): " + options);

        int before = cd.charges().size();
        cd.type("Charges", "");
        String a1 = cd.add();
        check("T5.1 Add with empty Category and Charges", "Leave Category '-Select-' and Charges empty, click Add", "Warning 'Please Select Category Name'; no row added",
                a1.contains("Please Select Category Name") && cd.charges().size() == before, "Message: '" + a1 + "'; rows " + before + " -> " + cd.charges().size());
        cd.type("Charges", "25.00");
        String a2 = cd.add();
        check("T5.2 Add with Charges but no Category", "Enter Charges 25.00, leave Category '-Select-', click Add", "Warning 'Please Select Category Name'; no row added",
                a2.contains("Please Select Category Name") && cd.charges().size() == before, "Message: '" + a2 + "'; rows " + before + " -> " + cd.charges().size());

        String category = null;
        List<String> used = new ArrayList<>();
        for (String[] r : initial) used.add(r[0]);
        for (String o : options) if (!used.contains(o)) { category = o; break; }
        if (category == null) {
            String why = "no unused Linen Category is offered on this environment (configure one in Linen Category Master)";
            not("SKIPPED", "T2.2 Select a valid Category", "Select a Category", "Category selected and shown", why);
            not("SKIPPED", "T3 Charges Added", "Select Category, enter Charges, click Add", "Row added to the Charges Details list", why);
            not("SKIPPED", "T5.3-T5.5 Category-dependent validation", "Empty Charges / duplicate Category / non-numeric Charges", "Warnings shown", why);
            not("SKIPPED", "T6 Data consistency", "Compare selected category/charge with the list", "Consistent", why);
        } else {
            check("T2.2 Select a valid Category", "Select Category '" + category + "'", "The category is selected and shown", category.equals(cd.choose("Category", category)), cd.selected("Category"));
            cd.type("Charges", "");
            String a3 = cd.add();
            check("T5.3 Add with Category but empty Charges", "Category '" + category + "', Charges empty, click Add", "Warning 'Please Select Charges'; no row added",
                    a3.contains("Please Select Charges") && cd.charges().size() == before, "Message: '" + a3 + "'");
            cd.choose("Category", category);
            cd.type("Charges", "25.00");
            cd.add();
            List<String[]> rows = cd.charges();
            String[] last = rows.isEmpty() ? new String[]{"", ""} : rows.get(rows.size() - 1);
            check("T3 Charges Added", "Category '" + category + "', Charges '25.00', click Add", "New row in the list",
                    rows.size() == before + 1 && category.equals(last[0]) && last[1].startsWith("25"), "Rows " + before + " -> " + rows.size() + "; last " + last[0] + " / " + last[1]);
            boolean complete = !rows.isEmpty();
            for (String[] r : rows) complete &= !r[0].isBlank() && !r[1].isBlank();
            check("T4.2 List Charges Details after Add", "Read the list after adding", "Every row has a View button, a Category and a Charges value", complete, rows.size() + " row(s)");
            cd.choose("Category", category);
            cd.type("Charges", "30.00");
            String a4 = cd.add();
            check("T5.4 Duplicate Category", "Select the same Category again, Charges 30.00, click Add", "Warning 'Please Select Different Category'; no second row",
                    a4.contains("Please Select Different Category") && cd.charges().size() == rows.size(), "Message: '" + a4 + "'; rows " + rows.size() + " -> " + cd.charges().size());
            String second = null;
            for (String o : options) if (!used.contains(o) && !o.equals(category)) { second = o; break; }
            if (second == null) not("SKIPPED", "T5.5 Non-numeric Charges", "Second category + Charges 'abc', click Add", "Rejected as not a number", "no second unused Linen Category");
            else {
                int n = cd.charges().size();
                cd.choose("Category", second);
                String held = cd.type("Charges", "abc");
                String a5 = cd.add();
                check("T5.5 Non-numeric Charges", "Category '" + second + "', Charges 'abc', click Add", "Charges must be numeric - 'abc' rejected",
                        !held.equals("abc") || cd.charges().size() == n, "Box held '" + held + "'; message '" + a5 + "'; rows " + n + " -> " + cd.charges().size());
            }
            int idx = -1;
            List<String[]> table = cd.charges();
            for (int i = 0; i < table.size(); i++) if (table.get(i)[0].equals(category)) idx = i;
            check("T6.1 Selected values vs list", "Compare the selected Category / entered Charges with the table row", "Row for the category shows the entered charge",
                    idx >= 0 && table.get(idx)[1].startsWith("25"), idx >= 0 ? table.get(idx)[0] + " / " + table.get(idx)[1] : "row not found");
            boolean viewed = idx >= 0 && cd.view(idx);
            check("T6.2 View (eye) loads the row back", "Click View on the row", "Category and Charges loaded into the fields",
                    viewed && category.equals(cd.selected("Category")) && cd.value("Charges").startsWith("25"),
                    viewed ? "Category '" + cd.selected("Category") + "', Charges '" + cd.value("Charges") + "'" : "View button not clickable");
        }
        noWrites("Safety: nothing sent before Save", "Watch the API calls up to this point");
        String done = "The application confirms that the Linen Item is saved";
        if (!write) not("NOT RUN", "Click Save", "Click Save on Charges Details", done, "Save creates a Linen Item");
        else if (cd.charges().size() <= before) not("SKIPPED", "Click Save", "Click Save on Charges Details", done, "no charge could be added, so there is nothing to save");
        else {
            String m = cd.save();
            check("Click Save", "Click Save on Charges Details", done, com.kpj.pages.AncillaryServices_page.Linen_page.LinenScreen.saved(m), m.isEmpty() ? "No message shown" : m);
        }
        cd.press("Back");
    }
}
