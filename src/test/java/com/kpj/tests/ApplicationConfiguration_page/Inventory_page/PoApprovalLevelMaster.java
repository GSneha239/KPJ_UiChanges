package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

/** Application Configuration &gt; Inventory &gt; <b>PO Approval Level Master</b>. The steps are in {@link ApprovalLevelFlow}. */
public class PoApprovalLevelMaster extends ApprovalLevelFlow {

    public PoApprovalLevelMaster() { super("ApplicationConfiguration_Inventory_PoApprovalLevelMaster"); }

    public static void main(String[] args) {
        PoApprovalLevelMaster t = new PoApprovalLevelMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() { run("PO Approval Level Master", "/inventory/config/po-approval-level"); }
}
