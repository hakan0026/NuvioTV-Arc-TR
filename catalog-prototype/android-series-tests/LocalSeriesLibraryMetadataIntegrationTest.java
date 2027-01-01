package com.nuvio.tv.data.repository;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import com.nuvio.tv.data.repository.LocalSeriesLibraryMetadata.*;

public final class LocalSeriesLibraryMetadataIntegrationTest {
    private static int passed;
    private static final String FIXTURE =
        "ARC_LOCAL_SERIES_V1\n"+
        "SERIES\ta\tANIMATION\t2014\ttt9895101\t81001\tForest of Light\tIşık Vadisi\tIşık Ormanı\n"+
        "SERIES\tb\tSERIES\t2014\ttt9895102\t81002\tQuiet Station\tSessiz İstasyon\tIşık Vadisi\n"+
        "SERIES\tc\tSERIES\t2024\t\t\tForest of Light\tIşık Vadisi\n"+
        "SEASON\ta0\ta\t0\t\t81001\n"+
        "SEASON\ta2\ta\t2\t\t82002\n"+
        "SEASON\tb1\tb\t1\t\t83001\n"+
        "EPISODE\ta01\ta\ta0\t1\ttt9895300\t81001\n"+
        "EPISODE\ta25\ta\ta2\t5\ttt9895305\t84005\n"+
        "EPISODE\tb11\tb\tb1\t1\t\t85001\n";
    private static ByteArrayInputStream data(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }
    private static void expect(String name, State expected, Diagnostic actual) {
        if (actual.state!=expected) throw new AssertionError(name+" expected "+expected+" got "+actual.state);
        passed++; System.out.println("PASS "+name);
    }
    private static void check(String name, boolean yes) {
        if (!yes) throw new AssertionError(name);
        passed++; System.out.println("PASS "+name);
    }
    public static void main(String[] args) {
        Session session=new Session();
        expect("no collection never searches",State.NO_COLLECTION,session.query("Işık Vadisi","2014","",""));
        expect("import local TSV",State.COLLECTION_READY,session.importCollection(data(FIXTURE)));
        check("exact imported count",session.diagnostic().seriesCount==3);
        expect("manual Turkish title normalization",State.MATCHED_SERIES,session.query("ISIK ORMANI","2014","",""));
        expect("manual original title and specific episode",State.MATCHED_EPISODE,session.query("Forest of Light","2014","2","5"));
        expect("special season zero",State.MATCHED_EPISODE,session.query("Işık Ormanı","2014","0","1"));
        expect("normal series",State.MATCHED_EPISODE,session.query("Sessiz İstasyon","2014","1","1"));
        expect("ambiguous alias refused",State.IDENTITY_AMBIGUOUS,session.query("Işık Vadisi","2014","0","1"));
        expect("separate release year",State.MATCHED_SERIES,session.query("Forest of Light","2024","",""));
        expect("no episode fallback",State.EPISODE_MISMATCH,session.query("Forest of Light","2014","1","5"));
        expect("missing title",State.IDENTITY_NOT_FOUND,session.query("Not present","2014","",""));
        expect("invalid episode alone",State.INVALID_QUERY,session.query("Forest of Light","2014","","1"));
        expect("year not guessed",State.INVALID_QUERY,session.query("Forest of Light","201x","",""));
        expect("invalid zero episode",State.INVALID_QUERY,session.query("Forest of Light","2014","0","0"));
        expect("invalid ordinal beyond limit",State.INVALID_QUERY,session.query("Forest of Light","2014","10000","1"));
        expect("library preview known release range",State.MATCHED_SERIES,
                session.queryPreview(new Preview("series","Forest of Light","2014–2017","tt9895101")));
        expect("library preview explicit IMDb resolves ambiguity",State.MATCHED_SERIES,
                session.queryPreview(new Preview("tv","Işık Vadisi","2014","tt9895102")));
        expect("preview conflicting IMDb not bypassed",State.IDENTITY_CONFLICT,
                session.queryPreview(new Preview("series","Forest of Light","2014","tt9895102")));
        expect("preview unknown year no guessing",State.MISSING_YEAR,
                session.queryPreview(new Preview("series","Forest of Light","Unknown",null)));
        expect("preview invalid date range no guessing",State.MISSING_YEAR,
                session.queryPreview(new Preview("series","Forest of Light","2014–2000",null)));
        expect("film unchanged and not applicable",State.NOT_APPLICABLE,
                session.queryPreview(new Preview("movie","Forest of Light","2014","tt9895101")));
        Diagnostic aggregate=session.auditPreviews(Arrays.asList(
                new Preview("series","Forest of Light","2014","tt9895101"),
                new Preview("tv","Işık Vadisi","2014",null),
                new Preview("series","Quiet Station","2014","tt9895102"),
                new Preview("series","Quiet Station",null,null),
                new Preview("movie","Forest of Light","2014",null)));
        check("personal library aggregate distinct statuses",aggregate.audit.get(State.MATCHED_SERIES)==2
                && aggregate.audit.get(State.IDENTITY_AMBIGUOUS)==1
                && aggregate.audit.get(State.MISSING_YEAR)==1 && !aggregate.audit.containsKey(State.NOT_APPLICABLE));
        check("diagnostics contain only enums and counts",aggregate.seriesCount==3 && aggregate.audit.size()==3);
        expect("bad replacement rejected",State.IMPORT_REJECTED,session.importCollection(data(FIXTURE+"EPISODE\tbad\tb\ta2\t1\t\t\n")));
        check("failed replacement clears stale collection",!session.hasCollection());
        expect("no stale match after bad replacement",State.NO_COLLECTION,session.query("Forest of Light","2014","",""));
        expect("unknown row rejected",State.IMPORT_REJECTED,session.importCollection(data(FIXTURE+"LINK\thttps://invalid.example\n")));
        expect("empty file rejected",State.IMPORT_REJECTED,session.importCollection(data("ARC_LOCAL_SERIES_V1\n")));
        expect("malformed UTF-8 rejected",State.IMPORT_REJECTED,session.importCollection(new ByteArrayInputStream(new byte[]{(byte)0xc3,0x28})));
        expect("oversized input rejected",State.IMPORT_REJECTED,session.importCollection(new ByteArrayInputStream(new byte[1024*1024+1])));
        expect("unreadable input rejected",State.IMPORT_REJECTED,session.importCollection(new InputStream(){
            @Override public int read() throws IOException { throw new IOException("synthetic unreadable input"); }
        }));
        expect("BOM and CRLF accepted",State.COLLECTION_READY,session.importCollection(data("\ufeff"+FIXTURE.replace("\n","\r\n"))));
        expect("clear local session",State.NO_COLLECTION,session.clear());
        check("cleared diagnostics and snapshot",session.diagnostic().seriesCount==0
                && session.diagnostic().audit.isEmpty() && !session.hasCollection());
        System.out.println("TOTAL "+passed+" passed");
    }
}
