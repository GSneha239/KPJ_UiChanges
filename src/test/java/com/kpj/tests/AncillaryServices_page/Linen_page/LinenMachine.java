package com.kpj.tests.AncillaryServices_page.Linen_page;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Linen Machine on L2: add a machine (only with -Ddevhis.allowSave=true), find it in the list, mandatory-field messages. */
public class LinenMachine extends LinenTestBase {

    public LinenMachine() { super("AncillaryServices_Linen_LinenMachine"); }

    public static void main(String[] args) { new LinenMachine().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Linen Machine", "Ancillary Services > Linen > Linen Machine", "Add a machine, find it in the list, check the mandatory-field messages.");
        com.kpj.pages.AncillaryServices_page.Linen_page.LinenMachine lm = new com.kpj.pages.AncillaryServices_page.Linen_page.LinenMachine(page);
        if (!open(lm, "Linen Machine")) return;

        String code = "LM" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss")), remark = "AUTOTEST Linen Machine " + code;
        String heldCode = lm.type("Code", code), heldRemark = lm.type("Remark", remark);
        check("Enter code and remark", "Enter the Code " + code + " and the Remark " + remark, "Both are entered",
                code.equals(heldCode) && remark.equals(heldRemark), "Code=" + heldCode + " | Remark=" + heldRemark);
        if (write) {
            String m = lm.submit();
            check("Click Submit", "Click Submit", "The save is sent to the server", !m.startsWith("Submit is disabled"), "Submit clicked");
            boolean ok = m.contains("Master Saved Successfully");
            check("Verify the success toast message", "Read the message shown after Submit", "'Master Saved Successfully'", ok, m.isEmpty() ? "No message shown" : m);
            if (ok) {
                lm.filterByCode(code);
                String row = lm.rowText(code);
                check("Verify the table", "Find Code '" + code + "' in the refreshed list", "The new machine is listed with its Remark and Status Active",
                        row.contains(remark) && row.contains("Active") && !row.contains("Inactive"), row.isEmpty() ? "Not in the list" : row);
                lm.filterByCode("");
            } else not("SKIPPED", "Verify the table", "Find the added Code in the refreshed list", "The new machine is listed (Active)", "the save was not confirmed");
        } else {
            not("NOT RUN", "Click Submit", "Click Submit", "The save is sent to the server", "Submit creates a record");
            not("NOT RUN", "Verify the success toast message", "Read the message shown after Submit", "'Master Saved Successfully'", "Submit was not clicked");
            not("NOT RUN", "Verify the table", "Find the added Code in the refreshed list", "The new machine is listed (Active)", "Submit was not clicked");
        }

        // mandatory fields: the save call is blocked for these two checks even when saving is allowed
        lm.press("Clear");
        int before = writes();
        String[] said = {"", ""};
        blocked(() -> said[0] = lm.submit());
        String a1 = said[0];
        check("T6a Code is mandatory", "Leave Code and Remark empty; click Submit (save API blocked)", "'Please Enter Code' warning; no save call",
                a1.contains("Please Enter Code") && writes() == before, "Message: " + a1 + (writes() > before ? " | DEFECT: save API called with an empty Code" : ""));
        lm.type("Code", "LMVALCHK");
        before = writes();
        blocked(() -> said[1] = lm.submit());
        String a2 = said[1];
        check("T6b Remark is mandatory", "Enter Code only (Remark empty); click Submit (save API blocked)", "'Please Enter Description' warning; no save call",
                a2.contains("Please Enter Description") && writes() == before, "Message: " + a2 + (writes() > before ? " | DEFECT: save API called with an empty Remark" : ""));
        lm.press("Clear");
    }
}
