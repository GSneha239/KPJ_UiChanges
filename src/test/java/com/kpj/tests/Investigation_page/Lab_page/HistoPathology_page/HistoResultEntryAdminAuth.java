package com.kpj.tests.Investigation_page.Lab_page.HistoPathology_page;


/** Search the finished histology results, correct one with a reason, save it, and check that it is stored. */
public class HistoResultEntryAdminAuth extends ResultEntryFlow {

    public HistoResultEntryAdminAuth() { super("Investigation_Lab_Histo Result Entry Admin Auth"); }

    public static void main(String[] args) {
        HistoResultEntryAdminAuth t = new HistoResultEntryAdminAuth();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Investigation - Lab - Histo Result Entry Admin Auth", "Investigation > Lab > Histopathology > Histo Result Entry Admin Auth",
                "Search the finished histology results, correct one with a reason, save it, and check that it is stored.");
        resultEntry(new com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page.HistoResultEntry(page, true));
    }
}
