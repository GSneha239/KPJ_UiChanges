package com.kpj.tests.Investigation_page.Lab_page.HistoPathology_page;


/** Search the pending histology orders, enter a result, save it, and check that it is stored. */
public class HistoResultEntry extends ResultEntryFlow {

    public HistoResultEntry() { super("Investigation_Lab_Histo Result Entry"); }

    public static void main(String[] args) {
        HistoResultEntry t = new HistoResultEntry();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Investigation - Lab - Histo Result Entry", "Investigation > Lab > Histopathology > Result Entry Histo (Histo Result Entry)",
                "Search the pending histology orders, enter a result, save it, and check that it is stored.");
        resultEntry(new com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page.HistoResultEntry(page, false));
    }
}
