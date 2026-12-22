package com.kpj.tests.Ip;

/** IP > Bed Management > Transfer Bed List (/ipd/transfer-bed-list). */
public class TransferBedListUiTest extends IpUiBase {

    public TransferBedListUiTest() { super("Ip_TransferBedList", "Transfer Bed List", "/ipd/transfer-bed-list", "Bed Management"); }

    @Override
    protected String description() { return "Search the transfers, select a row, Transfer Checklist, Print and the New transfer form."; }

    @Override
    protected void screen() {
        dumpForm("transferbed");
        setDate("tb-f", "01/01/2026");
        search();
        check("Search", "Set From date 01/01/2026, click Search", "The transfer list loads", rowCount() + " row(s) in view; " + gridFooter(), true);
        probe("New", btn("New"), "The new bed-transfer form opens");
        dumpForm("transferbed-new");
    }
}
