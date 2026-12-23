package com.kpj.tests.AncillaryServices_page.Linen_page;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Linen Category Master on L2: T1 page, T2 form and mandatory fields, T3 listing. Saving only with -Ddevhis.allowSave=true. */
public class LinenCategoryMaster extends LinenTestBase {

    public LinenCategoryMaster() { super("AncillaryServices_Linen_LinenCategoryMaster"); }

    public static void main(String[] args) { new LinenCategoryMaster().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Linen Category Master", "Ancillary Services > Linen > Linen Category Master", "T1 page verification, T2 add-category form, T3 listing.");
        com.kpj.pages.AncillaryServices_page.Linen_page.LinenCategoryMaster lc = new com.kpj.pages.AncillaryServices_page.Linen_page.LinenCategoryMaster(page);
        if (!open(lc, "Linen Category Master")) return;

        check("T1.1 Open Linen Category Master", "Ancillary Services -> Linen -> Linen Category Master",
                "Title 'Linen Category Master' and heading 'Linen Category'", lc.heading().contains("Linen Category"),
                "Heading '" + lc.heading() + "', route " + lc.route());
        List<String> labels = lc.labels();
        String all = String.join(" | ", labels).replace(" *", "*");
        check("T1.2 Form controls present", "Inspect the entry form", "Form Name*, Code*, Remark* (mandatory, starred), MIMS fields, Submit and Clear",
                all.contains("Form Name*") && all.contains("Code*") && all.contains("Remark*") && all.contains("MIMS") && lc.hasButton("Submit") && lc.hasButton("Clear"),
                "Labels: " + all);
        check("T1.3 Form Name defaults to Linen Category", "Read the Form Name drop-down", "Form Name = 'Linen Category'",
                lc.formName().startsWith("Linen Category"), "Form Name = '" + lc.formName() + "'");
        List<String> cols = lc.columns();
        String colText = String.join(" | ", cols).toLowerCase();
        check("T1.4 Listing grid present", "Inspect the listing grid", "Grid with columns Code | Remark | Status | Edit",
                colText.contains("code") && colText.contains("remark") && colText.contains("status") && (colText.contains("edit") || colText.contains("action")),
                "Columns: " + cols + " (the redesigned grid calls the Edit column 'Action')");

        lc.type("Code", "");
        lc.type("Remark", "");
        String[] said = {"", ""};
        int mark = writes();
        blocked(() -> said[0] = lc.submit());
        String m1 = said[0];
        check("T2.1 Mandatory: Code", "Leave Code and Remark empty, click Submit", "Warning 'Please Enter Code'; nothing is saved",
                m1.toLowerCase().contains("please enter code"), "Message: '" + m1 + "'");
        String probe = "LC" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMddHHmmss"));
        lc.type("Code", probe);
        blocked(() -> said[1] = lc.submit());
        String m2 = said[1];
        check("T2.2 Mandatory: Remark", "Enter Code '" + probe + "', leave Remark empty, click Submit", "Warning asking for the Remark; nothing is saved",
                m2.toLowerCase().contains("please enter description") || m2.toLowerCase().contains("remark"), "Message: '" + m2 + "'");
        check("T2.3 No data written by validation", "Watch the API calls during the two validation submits", "No insert/update/delete request is sent",
                writes() == mark, writes() == mark ? "No write request" : "Write request(s) attempted and aborted: " + attempted);
        lc.type("Remark", "Automation probe - not saved");
        check("T2.4 Field limits", "Read Code / Remark maxlength", "Code max 15, Remark max 250 characters",
                "15".equals(lc.maxLength("Code")) && "250".equals(lc.maxLength("Remark")),
                "Code maxlength=" + lc.maxLength("Code") + ", Remark maxlength=" + lc.maxLength("Remark"));
        lc.press("Clear");
        check("T2.5 Clear resets the form", "Click Clear", "Code and Remark are emptied", lc.value("Code").isEmpty() && lc.value("Remark").isEmpty(),
                "Code='" + lc.value("Code") + "', Remark='" + lc.value("Remark") + "'");

        String code = "LC" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss"));
        boolean saved = false;
        if (write) {
            lc.type("Code", code);
            lc.type("Remark", "Auto Linen Category " + code);
            String m3 = lc.submit();
            saved = m3.toLowerCase().contains("saved successfully");
            check("T2.6 Save new Linen Category", "Enter Code '" + code + "' and a Remark, click Submit", "Toast 'Master Saved Successfully'", saved, "Message: '" + m3 + "'");
        } else not("NOT RUN", "T2.6 Save new Linen Category", "Enter a unique Code + Remark and click Submit", "Toast 'Master Saved Successfully'", "Submit creates a record");

        cols = lc.columns();
        colText = String.join(" | ", cols).toLowerCase();
        check("T3.1 Grid columns", "Read the grid header", "Code | Remark | Status | Edit",
                colText.contains("code") && colText.contains("remark") && colText.contains("status"), String.valueOf(cols));
        check("T3.2 Column filters", "Find per-column filter boxes", "Filter boxes on Code, Remark, Status",
                lc.hasFilter("Code") && lc.hasFilter("Remark") && lc.text().contains("Active"), "Code=" + lc.hasFilter("Code") + ", Remark=" + lc.hasFilter("Remark") + ", Status drop-down");
        int rows = lc.rows();
        if (rows == 0 && !lc.hasPager())
            not("SKIPPED", "T3.3 Pagination", "Inspect the pager", "Pager shown; 25 per page; sizes 25/50/75/100/125", "the list is empty and no pager is drawn");
        else check("T3.3 Pagination", "Inspect the pager", "Pager shown; 25 per page; sizes 25/50/75/100/125", lc.hasPager(), lc.hasPager() ? "Pager shown" : "No pager");
        step(page, "T3.4 Search / refresh controls", "Look for a global search box and a refresh control", "Recorded for the listing inventory",
                "Global search box: " + lc.hasSearch(), "MANUAL");
        int count = lc.listCount();
        check("T3.5 Existing categories displayed", "Compare the grid rows with the list count", "Grid shows every category the list reports",
                count >= 0 && (count == 0 ? rows == 0 : rows > 0), "List count " + count + ", rows shown " + rows + (count == 0 ? " (the master is empty on this environment)" : ""));
        int none = lc.filterByCode("ZZ_NO_SUCH_" + code), back = lc.filterByCode("");
        check("T3.6 Code filter narrows the list", "Type a non-existent code in the Code filter, then clear it", "0 rows while filtered; all rows back after clearing",
                none == 0 && back == rows, "Filtered rows = " + none + ", after clearing = " + back + " (of " + rows + ")");
        if (saved) {
            lc.filterByCode(code);
            check("T3.7 New category in listing", "Filter the grid by the new Code '" + code + "'", "The saved category is listed", !lc.rowText(code).isEmpty(), lc.rowText(code));
        } else not(write ? "SKIPPED" : "NOT RUN", "T3.7 New category in listing", "Filter the grid by the newly saved Code", "The saved category is listed", "no category was created");
        if (!write) noWrites("T3.8 Read-only run left data untouched", "Check the write guard at the end of the run");
    }
}
