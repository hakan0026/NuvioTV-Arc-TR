import com.nuvio.tv.core.plugin.ArcReviewedSourcePolicy;
import com.nuvio.tv.core.health.ArcCandidateHealth;
import com.nuvio.tv.data.repository.LocalSeriesLibraryMetadata;
import com.nuvio.tv.data.repository.LocalSeriesLibraryMetadata.*;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

public class ArcSourceSafetyRegression {
    static int count;
    static void check(boolean b,String name) { if(!b)throw new AssertionError(name); count++; System.out.println("PASS "+name); }
    static final String D="a".repeat(64);
    static Preview row(String kind,String name,String imdb,String tmdb,String s,String e) {
        return new Preview(kind,name,"2012",imdb,tmdb,s,e);
    }
    public static void main(String[] args) {
        var verified=new ArcReviewedSourcePolicy.Evidence("local-fixture","demo","1",D,true,true,false);
        check(ArcReviewedSourcePolicy.eligible(verified,"local-fixture","demo","1",D,true),"exact authorized digest");
        check(!ArcReviewedSourcePolicy.eligible(verified,"local-fixture","demo","2",D,true),"new version not covered");
        check(!ArcReviewedSourcePolicy.eligible(verified,"local-fixture","demo","1","b".repeat(64),true),"changed digest");
        check(!ArcReviewedSourcePolicy.eligible(verified,"local-fixture","demo","1",D,false),"manifest disabled");
        check(!ArcReviewedSourcePolicy.eligible(new ArcReviewedSourcePolicy.Evidence("local-fixture","demo","1",D,false,true,false),"local-fixture","demo","1",D,true),"no rights");
        check(!ArcReviewedSourcePolicy.eligible(new ArcReviewedSourcePolicy.Evidence("local-fixture","demo","1",D,true,false,false),"local-fixture","demo","1",D,true),"runtime not verified");
        check(!ArcReviewedSourcePolicy.eligible(new ArcReviewedSourcePolicy.Evidence("local-fixture","demo","1",D,true,true,true),"local-fixture","demo","1",D,true),"elevated scope");
        check(ArcReviewedSourcePolicy.reviewedDigest("unknown","demo","1",null)==null,"production registry fail closed");
        check(ArcReviewedSourcePolicy.manifestEntry("demo","1.0","plugins/demo.js"),"synthetic schema");
        check(!ArcReviewedSourcePolicy.manifestEntry("demo","1.0","../demo.js"),"path traversal rejected");
        check(!ArcReviewedSourcePolicy.manifestEntry("demo","1.0","https://example.invalid/demo.js"),"absolute remote path rejected");
        boolean[] allowed={true,false,true}, choices={true,false,false,false};
        ArcReviewedSourcePolicy.toggleEligible(allowed,choices);
        check(!choices[0] && choices[1] && !choices[2] && choices[3],"bulk selects reviewed only");
        ArcReviewedSourcePolicy.toggleEligible(allowed,choices);
        check(!choices[0] && !choices[1] && !choices[2] && !choices[3],"bulk clear");
        ArcReviewedSourcePolicy.toggleEligible(new boolean[]{false,false},new boolean[]{true,false,false});
        check(!ArcReviewedSourcePolicy.eligible(null,"local-fixture","demo","1",D,true),"missing evidence");
        var H=ArcCandidateHealth.empty();
        long now=1000;
        var first=ArcCandidateHealth.failure(H,ArcCandidateHealth.State.UNSUPPORTED,now);
        check(ArcCandidateHealth.canAuto(first,now,true),"single failure no cooldown");
        var second=ArcCandidateHealth.failure(first,ArcCandidateHealth.State.UNSUPPORTED,now+1);
        check(!ArcCandidateHealth.canAuto(second,now+2,true),"second failure cooldown");
        check(ArcCandidateHealth.canAuto(second,now+1+ArcCandidateHealth.COOLDOWN_MS,true),"cooldown expires");
        check(ArcCandidateHealth.canAuto(ArcCandidateHealth.reset(),now,true),"undo cooldown");
        check(!ArcCandidateHealth.canAuto(ArcCandidateHealth.reset(),now,false),"undo cannot grant permission");
        check(ArcCandidateHealth.classify(3003,null)==ArcCandidateHealth.State.UNSUPPORTED,"3003 container separate");
        check(ArcCandidateHealth.classify(3003,403)==ArcCandidateHealth.State.PERMISSION,"HTTP permission precedence");
        check(ArcCandidateHealth.classify(3003,503)==ArcCandidateHealth.State.TEMPORARY,"HTTP temporary precedence");
        check(ArcCandidateHealth.classify(2004,404)==ArcCandidateHealth.State.UNVERIFIED,"404 not whole source failure");
        check(ArcCandidateHealth.classify(4003,null)==ArcCandidateHealth.State.UNVERIFIED,"decoder generic unclassified");
        var session=new Session();
        // Bibliographic series identity only. Season/episode ordinals below are synthetic fixture rows,
        // not claims of a media location, episode external identifier or audio availability.
        String fixture=LocalSeriesLibraryMetadata.HEADER+"\n"+
            "SERIES\tgf\tANIMATION\t2012\ttt1865718\t40075\tGravity Falls\tEsrarengiz Kasaba\n"+
            "SEASON\ts1\tgf\t1\t\t\nSEASON\ts2\tgf\t2\t\t\n"+
            "EPISODE\te1\tgf\ts1\t1\t\t\nEPISODE\te2\tgf\ts2\t1\t\t\n"+
            "SERIES\tnormal\tSERIES\t2012\t\t\tFixture Drama\tDeneme Dizisi\n";
        check(session.importCollection(new ByteArrayInputStream(fixture.getBytes(StandardCharsets.UTF_8))).state==State.COLLECTION_READY,"bibliographic fixture");
        check(session.queryPreview(row("animation","Esrarengiz Kasaba","tt1865718","40075","1","1")).state==State.MATCHED_EPISODE,"Turkish animation S1E1");
        check(session.queryPreview(row("tv","Gravity Falls","tt1865718","40075","2","1")).state==State.MATCHED_EPISODE,"original TV title S2E1");
        check(session.queryPreview(row("anime","Gravity Falls","tt1865718","40075","2","1")).state==State.MATCHED_EPISODE,"animation category is not absolute ordering");
        check(session.queryPreview(row("tv","Gravity Falls","tt1865718","40076","2","1")).state==State.IDENTITY_CONFLICT,"TMDB conflict");
        check(session.queryPreview(row("tv","Gravity Falls","tt1865718","40075","2","2")).state==State.EPISODE_MISMATCH,"wrong episode fails closed");
        check(session.queryPreview(row("tv","Deneme Dizisi",null,null,null,null)).state==State.MATCHED_SERIES,"normal series");
        check(session.queryPreview(row("anime","Deneme Dizisi",null,null,null,null)).state==State.IDENTITY_CONFLICT,"animation filter");
        System.out.println(count+"/" + count + " new source safety regressions");
    }
}
