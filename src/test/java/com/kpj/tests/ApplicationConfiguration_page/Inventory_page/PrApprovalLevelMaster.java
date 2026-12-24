package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

/** Application Configuration &gt; Inventory &gt; <b>PR Approval Level Master</b>. The steps are in {@link ApprovalLevelFlow}. */
public class PrApprovalLevelMaster extends ApprovalLevelFlow {

    public PrApprovalLevelMaster() { super("ApplicationConfiguration_Inventory_PrApprovalLevelMaster"); }

    public static void main(String[] args) {
        PrApprovalLevelMaster t = new PrApprovalLevelMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() { run("PR Approval Level Master", "/inventory/config/pr-approval-level"); }
}
