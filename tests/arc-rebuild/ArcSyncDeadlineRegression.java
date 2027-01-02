import com.nuvio.tv.ui.screens.player.ArcSyncBudget;
import com.nuvio.tv.ui.screens.player.ArcTvLocalAudioPolicy;
import java.util.Random;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class ArcSyncDeadlineRegression {
    static int passed;
    static void check(boolean ok,String name) {
        if (!ok) throw new AssertionError(name);
        passed++;
        System.out.println("PASS " + name);
    }
    // In-memory synthetic mono PCM WAV, 8 kHz, 20 ms bins. No external assets.
    static byte[] wav(double[] energy) {
        int frames=energy.length*160, bytes=frames*2;
        var b=ByteBuffer.allocate(44+bytes).order(ByteOrder.LITTLE_ENDIAN);
        b.put(new byte[]{'R','I','F','F'}).putInt(bytes+36).put(new byte[]{'W','A','V','E','f','m','t',' '})
            .putInt(16).putShort((short)1).putShort((short)1).putInt(8000).putInt(16000)
            .putShort((short)2).putShort((short)16).put(new byte[]{'d','a','t','a'}).putInt(bytes);
        for(double e:energy) for(int i=0;i<160;i++)
            b.putShort((short)((i%2==0?1:-1)*e));
        return b.array();
    }
    static double[] envelope(byte[] wav) {
        var b=ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        b.position(44);
        double[] out=new double[(wav.length-44)/320];
        for(int k=0;k<out.length;k++) {
            double sum=0;
            for(int i=0;i<160;i++) { double x=b.getShort()/32768.0; sum+=x*x; }
            out[k]=Math.log(1e-7+sum/160);
        }
        for(int k=out.length-1;k>0;k--) out[k]-=out[k-1];
        out[0]=0;
        return out;
    }
    public static void main(String[] args) {
        var b = new ArcSyncBudget(1_000);
        b.phase(ArcSyncBudget.Phase.BUFFER, 20_000);
        check(b.beginAnalysis(29_000), "first analysis includes preparation");
        check(b.time(ArcSyncBudget.Phase.PREPARATION, 29_000)==19_000, "preparation measured");
        check(b.time(ArcSyncBudget.Phase.BUFFER, 29_000)==9_000, "buffer measured");
        check(b.remaining(60_999)==1, "one millisecond before limit");
        check(!b.running(61_000) && b.end()==ArcSyncBudget.End.TIMEOUT, "absolute 60s deadline");
        check(!b.beginAnalysis(80_000), "late analysis rejected");
        check(b.elapsed(900_000)==60_000, "no ten-minute analysis loop");
        b.finish(ArcSyncBudget.End.SUCCESS, 80_000);
        check(b.end()==ArcSyncBudget.End.TIMEOUT, "late success cannot revive deadline");
        b = new ArcSyncBudget(10_000);
        b.phase(ArcSyncBudget.Phase.BUFFER, 12_000);
        for(int i=0;i<3;i++) {
            check(b.beginAnalysis(18_000+i*4_000), "bounded retry "+(i+1));
            b.miss(18_500+i*4_000);
        }
        check(b.end()==ArcSyncBudget.End.NO_MATCH && !b.beginAnalysis(31_000), "fourth retry blocked");
        b = new ArcSyncBudget(0);
        b.phase(ArcSyncBudget.Phase.BUFFER, 3_000);
        b.beginAnalysis(9_000);
        b.phase(ArcSyncBudget.Phase.APPLY, 11_000);
        b.finish(ArcSyncBudget.End.SUCCESS,12_000);
        check(b.elapsed(30_000)==12_000 && b.time(ArcSyncBudget.Phase.ANALYSIS,30_000)==2000 &&
            b.time(ArcSyncBudget.Phase.APPLY,30_000)==1000, "separate analysis and application timings");
        check(!b.beginAnalysis(45_000), "seek/resume cannot reopen completed budget");
        b = new ArcSyncBudget(0);
        b.beginAnalysis(10_000);
        b.finish(ArcSyncBudget.End.MANUAL,10_100);
        b.finish(ArcSyncBudget.End.SUCCESS,10_200);
        check(b.end()==ArcSyncBudget.End.MANUAL, "manual wins race with in-flight analysis");
        var p = new ArcTvLocalAudioPolicy.Session();
        long token = p.request(0,false);
        check(p.manual(token,740), "manual queued before track confirmation");
        check(p.confirm(token,1,1) && p.delayMs()==740, "queued manual survives confirmation");
        check(!p.measured(token,-960) && p.delayMs()==740, "automatic cannot override manual");
        long rebuilt = p.request(p.delayMs(),p.manual());
        check(rebuilt!=token && p.confirm(rebuilt,1,1) && p.delayMs()==740 && p.manual(), "rebuild preserves manual");
        check(!p.measured(token,500), "stale player result rejected");
        check(!p.manual(rebuilt,3001) && p.delayMs()==740 && p.active(), "invalid manual preserves active source");
        // Synthetic envelope: asymmetric offset, independent gain/low noise, no media obtained externally.
        Random r = new Random(171);
        double[] original = new double[900], audio = new double[900];
        for(int i=0;i<900;i++) original[i]=r.nextGaussian();
        for(int i=0;i<900;i++) audio[i]=i+47<900 ? 1.4*original[i+47]+0.06*r.nextGaussian() : r.nextGaussian();
        check(Integer.valueOf(940).equals(ArcTvLocalAudioPolicy.estimate(original,audio)), "synthetic 940ms matching direction");
        for(int i=0;i<900;i++) audio[i]=r.nextGaussian();
        check(ArcTvLocalAudioPolicy.estimate(original,audio)==null, "unrelated synthetic sound rejected");
        double[] amplitude=new double[900], shifted=new double[900];
        for(int i=0;i<900;i++) amplitude[i]=400+r.nextInt(10000);
        for(int i=0;i<900;i++) shifted[i]=i>=63 ? amplitude[i-63]*0.7 : 400+r.nextInt(7000);
        check(Integer.valueOf(-1260).equals(ArcTvLocalAudioPolicy.estimate(
            envelope(wav(amplitude)),envelope(wav(shifted)))), "synthetic PCM WAV 1260ms delay");
        System.out.println("New sync deadline regression: "+passed+"/"+passed);
    }
}
