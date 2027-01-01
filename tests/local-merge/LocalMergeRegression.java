// SPDX-License-Identifier: GPL-3.0-only
package com.nuvio.tv.ui.screens.localmerge;
import java.io.File;
public final class LocalMergeRegression {
    private static int n;
    private static void check(String name,boolean ok){if(!ok)throw new AssertionError(name);n++;System.out.println("PASS "+name);}
    public static void main(String[] args)throws Exception{
        double[] ref=LocalMergeSignal.markers(LocalMergeSignal.read(new File(args[0],"reference.wav")));
        short[] shifted=LocalMergeSignal.read(new File(args[0],"shifted.wav"));
        double[] dub=LocalMergeSignal.markers(shifted);
        LocalMergeSignal.Fit f=LocalMergeSignal.estimate(ref,dub);
        check("actual bundled PCM marker offset and rate",f!=null&&Math.abs(f.delaySeconds-.3)<.035&&Math.abs(f.ratio-1.04)<.005);
        check("bad markers refused",LocalMergeSignal.estimate(new double[]{1,2,3,4,5},new double[]{1,2,3,4,8})==null);
        for(int m:new int[]{0,150,-150}){
            short[] out=LocalMergeSignal.render(shifted,f,m);
            double[] p=LocalMergeSignal.markers(out);double err=0;
            for(int i=0;i<Math.min(p.length,ref.length);i++)err=Math.max(err,Math.abs(p[i]-ref[i]-m/1000.));
            check("render duration and marker alignment "+m+" ms",out.length==192000&&p.length==ref.length&&err<=.06);
            System.out.printf(java.util.Locale.ROOT,"MAX_ERROR_%d=%.1fms%n",m,err*1000);
            if(args.length>1)LocalMergeSignal.write(new File(args[1],"render-"+m+".wav"),out);
        }
        try{LocalMergeSignal.render(shifted,f,501);throw new AssertionError("limit");}catch(IllegalArgumentException good){check("manual bound",true);}
        LocalMergeTransaction t=new LocalMergeTransaction();
        check("invalid preflight does not mutate original",!t.begin("bad",false)&&t.active()==null&&!t.busy());
        check("prepare and select initial aligned",t.begin("auto",true)&&t.selected()&&"auto".equals(t.active()));
        check("invalid manual keeps current merged",!t.begin("bad",false)&&"auto".equals(t.active()));
        check("manual pending preserves prior merged",t.begin("manual",true)&&"auto".equals(t.active())&&"manual".equals(t.pending()));
        check("duplicate pending rejected",!t.begin("other",true));
        check("failed manual chooses prior merged",t.failed()==LocalMergeTransaction.Recovery.PREVIOUS_MERGED&&"auto".equals(t.pending()));
        check("successful rollback remains merged",t.selected()&&"auto".equals(t.active()));
        check("second manual succeeds",t.begin("manual2",true)&&t.selected()&&"manual2".equals(t.active()));
        check("active failure chooses original",t.failed()==LocalMergeTransaction.Recovery.ORIGINAL&&t.active()==null);
        check("original error no retry loop",t.failed()==LocalMergeTransaction.Recovery.NONE);
        check("failed initial merge returns original",t.begin("new",true)&&t.failed()==LocalMergeTransaction.Recovery.ORIGINAL);
        check("retry failure bounded",t.begin("a",true)&&t.selected()&&t.begin("b",true)&&t.failed()==LocalMergeTransaction.Recovery.PREVIOUS_MERGED&&t.failed()==LocalMergeTransaction.Recovery.ORIGINAL);
        System.out.printf(java.util.Locale.ROOT,"FIT %.6fs %.8f residual %.1fms%n",f.delaySeconds,f.ratio,f.residual*1000);
        System.out.println("TOTAL "+n+" actual Java/PCM and transaction checks, not Android player.");
    }
}
