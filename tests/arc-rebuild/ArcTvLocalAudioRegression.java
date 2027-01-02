import com.nuvio.tv.ui.screens.player.ArcTvLocalAudioPolicy;
import java.util.Random;

public final class ArcTvLocalAudioRegression {
    private static int passed;
    private static void check(boolean b, String label) {
        if (!b) throw new AssertionError(label);
        passed++;
    }
    private static double[] shift(double[] original, int lag) {
        double[] result = new double[original.length];
        for (int i=0;i<result.length;i++) {
            int source=i-lag;
            result[i]=source>=0 && source<original.length ? original[source] : 0;
        }
        return result;
    }
    public static void main(String[] args) {
        var s = new ArcTvLocalAudioPolicy.Session();
        check(!s.requested() && !s.active(), "default off");
        long a=s.request(0,false);
        check(s.current(a) && !s.active(), "prepare not active");
        check(!s.confirm(a,2,1), "original plus external rejected");
        check(!s.confirm(a,1,0), "silent selection rejected");
        check(s.confirm(a,1,1), "one selected external");
        check(s.manual(a,750) && s.active(), "manual preserves active source");
        check(!s.measured(a,250) && s.delayMs()==750, "manual wins late auto");
        check(!s.manual(a,3001) && s.delayMs()==750, "invalid offset retains previous");
        check(s.stop(a) && !s.active() && !s.requested(), "fallback returns original");
        check(!s.stop(a), "fallback once");
        check(!s.confirm(a,1,1), "stale callback rejected");
        long b=s.request(-500,true);
        check(s.confirm(b,1,1) && s.delayMs()==-500 && s.manual(), "restore manual");
        check(s.allowAuto(b) && s.measured(b,20) && s.active(), "explicit remeasure after manual");
        check(!s.manual(a,1), "old session cannot change delay");
        long c=s.request(0,false);
        check(s.confirm(c,1,1) && s.measured(c,-300) && s.delayMs()==-300, "valid automatic");
        check(!s.measured(c,null) && s.delayMs()==-300, "uncertain auto retains valid delay");
        Random rng=new Random(41);
        double[] orig=new double[900];
        for(int i=0;i<orig.length;i++) orig[i]=rng.nextDouble();
        check(Integer.valueOf(-740).equals(ArcTvLocalAudioPolicy.estimate(orig,shift(orig,37))), "late dub sign");
        check(Integer.valueOf(520).equals(ArcTvLocalAudioPolicy.estimate(orig,shift(orig,-26))), "early dub sign");
        check(Integer.valueOf(0).equals(ArcTvLocalAudioPolicy.estimate(orig,orig)), "aligned");
        check(ArcTvLocalAudioPolicy.estimate(orig,new double[900])==null,"silence");
        double[] other=new double[900];
        for(int i=0;i<other.length;i++) other[i]=rng.nextDouble();
        check(ArcTvLocalAudioPolicy.estimate(orig,other)==null,"unrelated");
        double[] conflicting=shift(orig,30), second=shift(orig,-30);
        System.arraycopy(second,450,conflicting,450,450);
        check(ArcTvLocalAudioPolicy.estimate(orig,conflicting)==null,"drift or mismatch");
        double[] bad=orig.clone(); bad[0]=Double.NaN;
        check(ArcTvLocalAudioPolicy.estimate(bad,orig)==null,"nonfinite");
        check(ArcTvLocalAudioPolicy.resumePosition(45_000,90_000)==45_000,"preserve seek/resume position");
        check(ArcTvLocalAudioPolicy.resumePosition(-1,90_000)==0,"clamp negative");
        check(ArcTvLocalAudioPolicy.resumePosition(90_000,90_000)==89_999,"clamp end");
        check("video".equals(ArcTvLocalAudioPolicy.failureSource(false,null,null)),"primary-only error");
        check("harici ses".equals(ArcTvLocalAudioPolicy.failureSource(true,"harici ses",null)),"external evidence");
        check("video".equals(ArcTvLocalAudioPolicy.failureSource(true,null,"video/avc")),"video renderer");
        check("birleşik kaynak".equals(ArcTvLocalAudioPolicy.failureSource(true,null,null)),"ambiguous not guessed");
        System.out.println("Arc TV local audio: "+passed+" new synthetic policy/estimator checks passed");
    }
}
