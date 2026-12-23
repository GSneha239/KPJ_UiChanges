package com.kpj.tests.AncillaryServices_page.HouseKeeping_page;

import java.util.ArrayList;
import java.util.List;

public class HouseKeepingStatus extends HouseKeepingTestBase {

    public HouseKeepingStatus() { super("AncillaryServices_HouseKeeping_HouseKeepingStatus"); }

    public static void main(String[] args) { new HouseKeepingStatus().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - House Keeping - House Keeping Status", "Ancillary Services > House Keeping > House Keeping Status",
                "Read the listed records, enter a new Code and a unique Remark, then Submit.");
        var hs = new com.kpj.pages.AncillaryServices_page.HouseKeeping_page.HouseKeepingStatus(page);
        if (!open(hs, "House Keeping -> House Keeping Status")) return;
        hs.showAll();
        List<String[]> rows = hs.existing();
        check("Read the statuses already in the table", "Read the House Keeping Status table", "The existing codes and remarks are known", true,
                rows.isEmpty() ? "The table is empty" : rows.size() + " listed: " + rows.stream().map(r -> r[0] + " = " + r[1]).toList());
        String[] pick = hs.pickNew(rows, 0);
        String code = hs.enter("Code", pick[0]);
        boolean codeOk = check("Enter code", "Enter a new Code in the existing format", "The code is accepted", code.equals(pick[0]), "Code = " + code, hs.problem);
        String remark = hs.enter("Remark", pick[1]);
        boolean remarkOk = check("Enter remark", "Enter a unique Remark", "The remark is accepted", remark.equals(pick[1]), "Remark = " + remark, hs.problem);
        String[] used = {code, remark};
        boolean saved = writeStep(codeOk && remarkOk, "Click Submit and verify the success message", "Click Submit", () -> {
            var result = hs.write("Submit");
            for (int retry = 1; retry < 3 && result.message.matches("(?is).*(already|duplicate|exist).*"); retry++) {
                String[] next = hs.pickNew(hs.existing(), retry);
                used[0] = hs.enter("Code", next[0]);
                used[1] = hs.enter("Remark", next[1]);
                result = hs.write("Submit");
            }
            return result;
        });
        if (saved) {
            boolean listed = hs.listed(used[0], used[1]);
            check("Verify the new record is listed", "Read the table again", "The new row is listed", listed, listed ? used[0] + " = " + used[1] : "Not found in the table");
            addSummary("Record created", used[0] + " / " + used[1]);
        } else {
            not(write ? "BLOCKED" : "NOT RUN", "Verify the new record is listed", "Read the table again", "The new row is listed", "no record was saved");
        }
        finish();
    }
}
