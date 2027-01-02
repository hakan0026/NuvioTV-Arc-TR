import com.nuvio.tv.ui.screens.player.ArcAuthorizedDocumentPolicy;
import com.nuvio.tv.data.repository.ArcCanonicalMetadata;
import com.nuvio.tv.core.health.ArcCandidateHealth;
import com.nuvio.tv.data.repository.LocalSeriesLibraryMetadata;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import static com.nuvio.tv.data.repository.ArcCanonicalMetadata.State.*;
public final class ArcAuthorizedReleaseRegression {
    private static int n;
    private static void check(String name,boolean condition) {
        if(!condition) throw new AssertionError(name);
        n++;
    }
    private static ArcCanonicalMetadata.State episode(String ownerType,String reqType,String req,int count, String epId) {
        return ArcCanonicalMetadata.check(ownerType,reqType,"tt1865718",req,"series","tmdb:tv:40075","tt1865718",
            "2012","2012–2016",1,2,count,epId,null);
    }
    public static void main(String[] args) {
        String s="1234:5678";
        check("same profile persisted grant",ArcAuthorizedDocumentPolicy.reusable(1,1,true,true,true,s,s));
        check("different profile",!ArcAuthorizedDocumentPolicy.reusable(1,2,true,true,true,s,s));
        check("OS grant revoked",!ArcAuthorizedDocumentPolicy.reusable(1,1,false,true,true,s,s));
        check("only temporary grant",!ArcAuthorizedDocumentPolicy.reusable(1,1,true,false,true,s,s));
        check("unsupported local audio",!ArcAuthorizedDocumentPolicy.reusable(1,1,true,true,false,s,s));
        check("changed document",!ArcAuthorizedDocumentPolicy.reusable(1,1,true,true,true,s,"1235:5678"));
        check("unknown fingerprint",!ArcAuthorizedDocumentPolicy.reusable(1,1,true,true,true,null,null));
        check("invalid fingerprint",!ArcAuthorizedDocumentPolicy.reusable(1,1,true,true,true,"x","x"));
        check("movie canonical",ArcCanonicalMetadata.kind("movie")==ArcCanonicalMetadata.Kind.FILM);
        check("animation is series",ArcCanonicalMetadata.kind("animation")==ArcCanonicalMetadata.Kind.SERIES);
        check("genre distinct",ArcCanonicalMetadata.animation("series",new String[]{"Animasyon"}));
        check("no forced animation",!ArcCanonicalMetadata.animation("series",new String[]{"Drama"}));
        check("localized year range","2012".equals(ArcCanonicalMetadata.startYear("2012–2016")));
        check("invalid year order",ArcCanonicalMetadata.startYear("2016–2012")==null);
        check("canonical animation request",episode("animation","tv","tt1865718:1:2",1,"tt9891002")==VERIFIED);
        check("normal series request",episode("series","series","tt1865718:1:2",1,"tt9891002")==VERIFIED);
        check("wrong episode",episode("series","series","tt1865718:1:3",1,"tt9891002")==EPISODE_CONFLICT);
        check("wrong series root",episode("series","series","tt9891001:1:2",1,"tt9891002")==IDENTITY_CONFLICT);
        check("wrong type",episode("animation","movie","tt1865718:1:2",1,"tt9891002")==TYPE_CONFLICT);
        check("duplicate ordinal",episode("series","series","tt1865718:1:2",2,"tt9891002")==EPISODE_CONFLICT);
        check("unknown ordinal",episode("series","series","tt1865718:1:2",0,null)==EPISODE_UNVERIFIED);
        check("standalone episode correct",episode("series","series","tt9891002",1,"tt9891002")==VERIFIED);
        check("standalone episode conflict",episode("series","series","tt9891003",1,"tt9891002")==EPISODE_CONFLICT);
        check("movie verified",ArcCanonicalMetadata.check("movie","movie","tt9891001","tt9891001","movie","tmdb:movie:999","tt9891001","2025","2025",null,null,0,null,null)==VERIFIED);
        check("year conflict",ArcCanonicalMetadata.check("movie","movie","tt9891001","tt9891001","movie","tmdb:movie:999","tt9891001","2025","2024",null,null,0,null,null)==YEAR_CONFLICT);
        check("unknown mapping",ArcCanonicalMetadata.check("movie","movie","tt9891001","tt9891001","movie","tmdb:movie:999",null,"2025","2025",null,null,0,null,null)==IDENTITY_UNVERIFIED);
        check("movie identity conflict",ArcCanonicalMetadata.check("movie","movie","tt9891001","tt9891002","movie","tt9891001","tt9891001","2025","2025",null,null,0,null,null)==IDENTITY_CONFLICT);
        check("3003 unsupported container",ArcCandidateHealth.failureKind(3003,null)==ArcCandidateHealth.FailureKind.CONTAINER_UNSUPPORTED);
        check("3001 malformed distinct",ArcCandidateHealth.failureKind(3001,null)==ArcCandidateHealth.FailureKind.CONTAINER_MALFORMED);
        check("3004 manifest distinct",ArcCandidateHealth.failureKind(3004,null)==ArcCandidateHealth.FailureKind.MANIFEST_UNSUPPORTED);
        check("HTTP distinct",ArcCandidateHealth.failureKind(3003,403)==ArcCandidateHealth.FailureKind.HTTP_PERMISSION);
        check("404 unverified",ArcCandidateHealth.classify(3003,404)==ArcCandidateHealth.State.UNVERIFIED);
        check("new decoder format unsupported",ArcCandidateHealth.classify(4006,null)==ArcCandidateHealth.State.UNSUPPORTED);
        check("rate limit temporary",ArcCandidateHealth.classify(3003,429)==ArcCandidateHealth.State.TEMPORARY);
        check("permission never auto",!ArcCandidateHealth.canAuto(ArcCandidateHealth.failure(ArcCandidateHealth.empty(),ArcCandidateHealth.State.PERMISSION,10),Long.MAX_VALUE,true));
        check("unrelated failures not charged",ArcCandidateHealth.classify(12345,null)==ArcCandidateHealth.State.UNVERIFIED);
        check("tvshow local metadata accepted",LocalSeriesLibraryMetadata.isSeries("tvshow"));
        String rows=LocalSeriesLibraryMetadata.HEADER+"\nSERIES\tgf\tANIMATION\t2012\ttt1865718\t40075\tGravity Falls\tEsrarengiz Kasaba\nSEASON\ts1\tgf\t1\t\t\nEPISODE\te2\tgf\ts1\t2\t\t\n";
        LocalSeriesLibraryMetadata.Session lib=new LocalSeriesLibraryMetadata.Session();
        check("bibliographic import",lib.importCollection(new ByteArrayInputStream(rows.getBytes(StandardCharsets.UTF_8))).state==LocalSeriesLibraryMetadata.State.COLLECTION_READY);
        check("TR bibliographic title",lib.queryPreview(new LocalSeriesLibraryMetadata.Preview("animation","Esrarengiz Kasaba","2012–2016","tt1865718","40075","1","2")).state==LocalSeriesLibraryMetadata.State.MATCHED_EPISODE);
        check("original title wrong episode",lib.queryPreview(new LocalSeriesLibraryMetadata.Preview("series","Gravity Falls","2012","tt1865718","40075","1","3")).state==LocalSeriesLibraryMetadata.State.EPISODE_MISMATCH);
        String digest="a".repeat(64);
        String r1=com.nuvio.tv.core.plugin.ArcReviewedSourcePolicy.receipt("local-test","fixture","1",digest,10);
        String r2=com.nuvio.tv.core.plugin.ArcReviewedSourcePolicy.receipt("local-test","fixture","1",digest,20);
        String r3=com.nuvio.tv.core.plugin.ArcReviewedSourcePolicy.receipt("local-test","fixture","2",digest,30);
        check("receipt no raw identity",r1!=null&&!r1.contains("fixture"));
        check("same source retained latest",com.nuvio.tv.core.plugin.ArcReviewedSourcePolicy.mergeReceipts(java.util.Set.of(r1),java.util.Set.of(r2)).equals(java.util.Set.of(r2)));
        check("different version binding",!r2.substring(0,64).equals(r3.substring(0,64)));
        check("invalid receipt dropped",com.nuvio.tv.core.plugin.ArcReviewedSourcePolicy.mergeReceipts(java.util.Set.of("garbage"),java.util.Set.of(r3)).equals(java.util.Set.of(r3)));
        check("invalid digest rejected",com.nuvio.tv.core.plugin.ArcReviewedSourcePolicy.receipt("local-test","fixture","1","bad",20)==null);
        System.out.println("Authorized local preferences, metadata and failure diagnostics: "+n+"/"+n+" PASS");
    }
}
