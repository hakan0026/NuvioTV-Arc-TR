// SPDX-License-Identifier: GPL-3.0-only
package com.nuvio.tv.ui.screens.localmerge;

import java.io.*;
import java.util.*;

/** Marker-only analysis for the bundled synthetic fixture. No dialog or arbitrary media matching. */
public final class LocalMergeSignal {
    public static final int RATE = 16000, SECONDS = 12, MAX_MANUAL_MS = 500;
    private LocalMergeSignal() {}
    public static final class Fit {
        public final double delaySeconds, ratio, residual;
        Fit(double d, double r, double e) { delaySeconds=d; ratio=r; residual=e; }
    }
    private static int u16(byte[] a, int n) { return (a[n]&255)|((a[n+1]&255)<<8); }
    private static long u32(byte[] a,int n) { return (long)u16(a,n)|((long)u16(a,n+2)<<16); }
    private static boolean tag(byte[] a,int n,String s) {
        if(n<0 || n+4>a.length)return false;
        for(int i=0;i<4;i++)if(a[n+i]!=(byte)s.charAt(i))return false;
        return true;
    }
    public static short[] read(File file) throws IOException {
        if(file.length()<44 || file.length()>1_000_000)throw new IOException("fixture size");
        byte[] a=new byte[(int)file.length()];
        try(DataInputStream in=new DataInputStream(new FileInputStream(file))){in.readFully(a);}
        if(!tag(a,0,"RIFF")||!tag(a,8,"WAVE")||u32(a,4)+8>a.length)throw new IOException("fixture container");
        boolean format=false; int data=-1,size=0;
        for(int p=12;p+8<=a.length;){
            long len=u32(a,p+4), next=p+8L+len+(len&1);
            if(next>a.length || next<=p)throw new IOException("fixture chunk");
            if(tag(a,p,"fmt ")){
                if(len<16||u16(a,p+8)!=1||u16(a,p+10)!=1||u32(a,p+12)!=RATE||u16(a,p+22)!=16)
                    throw new IOException("fixture format");
                format=true;
            }
            if(tag(a,p,"data")){data=p+8;size=(int)len;}
            p=(int)next;
        }
        if(!format||data<0||size<=0||(size&1)!=0)throw new IOException("fixture data");
        short[] r=new short[size/2]; for(int i=0;i<r.length;i++)r[i]=(short)u16(a,data+2*i);
        return r;
    }
    public static double[] markers(short[] s){
        int step=RATE/100; List<Double> result=new ArrayList<>();
        int start=-1;
        for(int i=0;i<=s.length/step;i++){
            long energy=0;
            if(i<s.length/step)for(int j=0;j<step;j++){long x=s[i*step+j];energy+=x*x;}
            boolean active=i<s.length/step&&energy/step>180000;
            if(active && start<0)start=i;
            if(!active && start>=0){if(i-start>=5)result.add(start/100.0); start=-1;}
        }
        double[] a=new double[result.size()]; for(int i=0;i<a.length;i++)a[i]=result.get(i); return a;
    }
    public static Fit estimate(double[] a,double[] b){
        if(a.length!=b.length||a.length<5)return null;
        double ma=0,mb=0; for(int i=0;i<a.length;i++){if(!Double.isFinite(a[i])||!Double.isFinite(b[i])||(i>0&&(a[i]<=a[i-1]||b[i]<=b[i-1])))return null;ma+=a[i];mb+=b[i];}
        ma/=a.length;mb/=b.length;
        double aa=0,ab=0;for(int i=0;i<a.length;i++){double x=a[i]-ma;aa+=x*x;ab+=x*(b[i]-mb);}
        if(aa<=0)return null;
        double r=ab/aa,d=mb-r*ma,e=0;for(int i=0;i<a.length;i++)e=Math.max(e,Math.abs(b[i]-(d+r*a[i])));
        return valid(d,r)&&e<=.025?new Fit(d,r,e):null;
    }
    private static boolean valid(double d,double r){return Double.isFinite(d)&&Double.isFinite(r)&&Math.abs(d)<=1&&r>=.95&&r<=1.05;}
    /** Linear sample mapping only for synthetic noise, not pitch-preserving speech processing. */
    public static short[] render(short[] s,Fit fit,int manualMs){
        if(fit==null||!valid(fit.delaySeconds,fit.ratio)||Math.abs((long)manualMs)>MAX_MANUAL_MS)throw new IllegalArgumentException("fixture alignment");
        short[] out=new short[RATE*SECONDS];
        for(int i=0;i<out.length;i++){
            double p=(i-manualMs*RATE/1000.0)*fit.ratio+fit.delaySeconds*RATE;
            int n=(int)Math.floor(p);
            if(n>=0&&n+1<s.length)out[i]=(short)Math.round(s[n]+(s[n+1]-s[n])*(p-n));
        }
        return out;
    }
    private static void le16(DataOutputStream o,int x)throws IOException{o.writeByte(x);o.writeByte(x>>8);}
    private static void le32(DataOutputStream o,int x)throws IOException{le16(o,x);le16(o,x>>16);}
    public static void write(File file,short[] samples)throws IOException{
        if(samples.length!=RATE*SECONDS)throw new IOException("duration");
        try(DataOutputStream o=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))){
            o.writeBytes("RIFF");le32(o,36+samples.length*2);o.writeBytes("WAVEfmt ");le32(o,16);
            le16(o,1);le16(o,1);le32(o,RATE);le32(o,RATE*2);le16(o,2);le16(o,16);
            o.writeBytes("data");le32(o,samples.length*2);for(short x:samples)le16(o,x);
        }
    }
}
