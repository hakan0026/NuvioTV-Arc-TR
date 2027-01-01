// SPDX-License-Identifier: GPL-3.0-only
package com.nuvio.tv.ui.screens.localmerge;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.widget.*;
import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.common.Tracks;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.FileDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.MergingMediaSource;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.ui.PlayerView;
import java.io.*;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.HashSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Debug-only, isolated bundled synthetic-media player. It never takes a stream URL,
 * queries an addon, modifies an existing controller, or overrides production language checks.
 * A merged source failure can require reprepare; uninterrupted playback is not guaranteed.
 */
@UnstableApi
public final class LocalMergedAudioActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final LocalMergeTransaction transaction = new LocalMergeTransaction();
    private ExoPlayer player;
    private PlayerView playerView;
    private TextView status;
    private File root, video;
    private short[] shifted;
    private LocalMergeSignal.Fit fit;
    private boolean closed, rendering, selecting, requestedPlay, resumeWhenVisible;
    private boolean restoringSession, visible;
    private long lastReadyPosition, generation;
    private int manualMs, pendingManualMs, activeManualMs, fileSequence;
    private String phase="ORIGINAL", lastError="Hata yok", codecReport="", formatReport="Biçim henüz doğrulanmadı";
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if(closed||player==null)return;
            if(player.getPlaybackState()==Player.STATE_READY && !transaction.busy())
                lastReadyPosition=player.getCurrentPosition();
            renderStatus();
            handler.postDelayed(this,400);
        }
    };

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        if((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE)==0){finish();return;}
        try {
            root=new File(getCacheDir(),"arc-local-merge-"+UUID.randomUUID());
            if(!root.mkdir())throw new IOException("cache");
            unpackFixtures();
            video=candidate("main.mp4");
            final File original=candidate("reference.wav");
            final File external=candidate("shifted.wav");
            buildUi();
            player=new ExoPlayer.Builder(this).build();
            playerView.setPlayer(player);
            player.addListener(listener);
            // Asset waveforms are only the project's synthetic marker fixtures.
            short[] ref=LocalMergeSignal.read(original);
            shifted=LocalMergeSignal.read(external);
            fit=LocalMergeSignal.estimate(LocalMergeSignal.markers(ref),LocalMergeSignal.markers(shifted));
            codecReport=queryCodecs();
            long start=saved==null?0:Math.max(0,saved.getLong("position",0));
            requestedPlay=saved!=null&&saved.getBoolean("play",false);
            restoringSession=saved!=null&&saved.getBoolean("merged",false);
            manualMs=saved==null?0:saved.getInt("manual",0);
            if(Math.abs((long)manualMs)>LocalMergeSignal.MAX_MANUAL_MS)manualMs=0;
            lastReadyPosition=start;
            replace(false,null,start);
            handler.post(tick);
        } catch(IOException|RuntimeException failure) {
            if(status!=null)status.setText("Sentetik deney başlatılamadı");
            else Toast.makeText(this,"Sentetik deney başlatılamadı",Toast.LENGTH_LONG).show();
            if(player!=null){player.release();player=null;}
            finish();
        }
    }

    private void unpackFixtures() throws IOException {
        HashSet<String> seen=new HashSet<>();
        int total=0;
        try(ZipInputStream in=new ZipInputStream(getAssets().open("arc_local_merge/fixtures.zip"))){
            ZipEntry entry; byte[] buffer=new byte[8192];
            while((entry=in.getNextEntry())!=null){
                String name=entry.getName();
                if(entry.isDirectory()||!("main.mp4".equals(name)||"reference.wav".equals(name)||"shifted.wav".equals(name))||!seen.add(name))
                    throw new IOException("fixture entry");
                try(OutputStream out=new FileOutputStream(new File(root,name))){
                    int n;while((n=in.read(buffer))!=-1){total+=n;if(total>1_500_000)throw new IOException("fixture size");out.write(buffer,0,n);}
                }
                in.closeEntry();
            }
        }
        if(seen.size()!=3)throw new IOException("missing fixture");
    }
    private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private void buildUi(){
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);layout.setPadding(dp(12),dp(8),dp(12),dp(8));
        layout.setBackgroundColor(Color.rgb(17,19,25));
        TextView title=new TextView(this);title.setText("Deneysel yerel ses • sentetik test");title.setTextColor(Color.WHITE);title.setTextSize(19);layout.addView(title);
        playerView=new PlayerView(this);playerView.setUseController(false);playerView.setFocusable(false);
        int height=Math.min(dp(300),Math.max(dp(140),getResources().getDisplayMetrics().heightPixels/3));
        layout.addView(playerView,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,height));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        LinearLayout controls=new LinearLayout(this);controls.setOrientation(LinearLayout.VERTICAL);
        status=new TextView(this);status.setTextColor(Color.WHITE);status.setTextSize(15);status.setPadding(0,dp(6),0,dp(6));controls.addView(status);
        button(controls,"Otomatik ölç ve dış sesi birleştir",()->requestManual(0));
        row(controls,"Gecikme −150 ms",()->requestManual(manualMs-150),"Gecikme +150 ms",()->requestManual(manualMs+150));
        row(controls,"−5 sn",()->seek(-5000),"+5 sn",()->seek(5000));
        row(controls,"Duraklat",()->play(false),"Devam et",()->play(true));
        button(controls,"Bozuk ses ön kontrolü (sentetik)",this::testBadPreflight);
        button(controls,"Orijinal ses / deneyden vazgeç",this::original);
        button(controls,"Tanılama raporunu kopyala",()->{
            ClipboardManager cb=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            if(cb!=null)cb.setPrimaryClip(ClipData.newPlainText("Yerel ses deneyi",report()));
            Toast.makeText(this,"Rapor kopyalandı",Toast.LENGTH_SHORT).show();
        });
        button(controls,"Kapat",this::finish);
        scroll.addView(controls);layout.addView(scroll,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,0,1));
        setContentView(layout);
    }
    private Button makeButton(String label,Runnable click){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setFocusable(true);b.setOnClickListener(v->click.run());return b;}
    private void button(LinearLayout layout,String label,Runnable click){layout.addView(makeButton(label,click),new LinearLayout.LayoutParams(-1,-2));}
    private void row(LinearLayout layout,String a,Runnable ra,String b,Runnable rb){
        LinearLayout line=new LinearLayout(this);line.setOrientation(LinearLayout.HORIZONTAL);
        line.addView(makeButton(a,ra),new LinearLayout.LayoutParams(0,-2,1));line.addView(makeButton(b,rb),new LinearLayout.LayoutParams(0,-2,1));layout.addView(line);
    }

    private File candidate(String name)throws IOException{
        File f=new File(root,name).getCanonicalFile();
        if(!root.getCanonicalFile().equals(f.getParentFile())||!f.isFile())throw new IOException("fixture path");
        return f;
    }
    private static MediaSource source(File f){
        return new ProgressiveMediaSource.Factory(FileDataSource::new).createMediaSource(MediaItem.fromUri(Uri.fromFile(f)));
    }
    private void replace(boolean merge,String track,long position)throws IOException{
        MediaSource main=source(video);
        MediaSource next=merge?new MergingMediaSource(false,false,main,source(candidate(track))):main;
        selecting=false;
        if(!merge){
            player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon().clearOverridesOfType(C.TRACK_TYPE_AUDIO).build());
            player.setVolume(1f);
        } else {
            // Avoid briefly selecting the original audio while the rebuilt merge chooses child 1.
            // This may give a short muted interval; it does not promise gapless switching.
            player.setVolume(0f);
        }
        player.setMediaSource(next,Math.max(0,position));
        player.prepare();
        player.setPlayWhenReady(requestedPlay&&visible);
    }
    private void play(boolean value){
        if(player==null)return;
        requestedPlay=value;player.setPlayWhenReady(value&&visible);
    }
    private void seek(long delta){
        if(player==null)return;
        long end=player.getDuration();
        long p=Math.max(0,player.getCurrentPosition()+delta);
        lastReadyPosition=end>0?Math.min(end,p):p;player.seekTo(lastReadyPosition);
    }
    private void requestManual(int target){
        if(player==null || closed || rendering || transaction.busy() || player.getPlaybackState()!=Player.STATE_READY)return;
        if(fit==null||Math.abs((long)target)>LocalMergeSignal.MAX_MANUAL_MS){phase="Ölçüm/elle ayar sınırı · mevcut ses korundu";return;}
        if(transaction.active()!=null&&target==activeManualMs)return;
        rendering=true;
        final long epoch=++generation;
        final String name="render-"+(++fileSequence)+".wav";
        final File f=new File(root,name);
        phase="Hazırlanıyor · mevcut ses devrede";
        worker.execute(()->{
            boolean ok=false;
            try{
                LocalMergeSignal.write(f,LocalMergeSignal.render(shifted,fit,target));
                ok=LocalMergeSignal.read(f).length==LocalMergeSignal.RATE*LocalMergeSignal.SECONDS;
            }catch(IOException|RuntimeException ignored){}
            final boolean valid=ok;
            handler.post(()->{
                if(closed||epoch!=generation){f.delete();if(closed&&root!=null)root.delete();return;}
                rendering=false;
                if(player==null||player.getPlaybackState()!=Player.STATE_READY||!valid||
                        player.getDuration()<=0||Math.abs(player.getDuration()-12000)>100||
                        !transaction.begin(name,valid)){
                    f.delete();phase="Ön kontrol reddedildi · mevcut ses korundu";return;
                }
                pendingManualMs=target;manualMs=target;lastReadyPosition=player.getCurrentPosition();
                startPending();
            });
        });
    }
    private void startPending(){
        phase="Birleştiriliyor"; long epoch=++generation;
        try{
            replace(true,transaction.pending(),lastReadyPosition);
            handler.postDelayed(()->{if(!closed&&generation==epoch&&transaction.busy()){
                lastError="TRACK_TIMEOUT; birleşik kaynak";recover();
            }},8000);
        }catch(IOException|RuntimeException e){lastError="START_ERROR / "+e.getClass().getSimpleName();recover();}
    }
    private void select(Tracks tracks){
        if(player==null||!transaction.busy())return;
        for(Tracks.Group group:tracks.getGroups()){
            if(group.getType()!=C.TRACK_TYPE_AUDIO||!group.getMediaTrackGroup().id.startsWith("1:"))continue;
            for(int i=0;i<group.length;i++){
                if(!group.isTrackSupported(i))continue;
                Format fmt=group.getTrackFormat(i);
                formatReport="Ses: "+fmt.sampleMimeType+" · "+fmt.channelCount+" kanal · "+fmt.sampleRate+" Hz";
                if(group.isTrackSelected(i)){
                    if(player.getPlaybackState()!=Player.STATE_READY)return;
                    if(transaction.selected()){
                        activeManualMs=pendingManualMs;manualMs=activeManualMs;selecting=false;
                        phase="Harici parça seçildi (çıkış cihazda doğrulanmalı)";
                        generation++;player.setVolume(1f);deleteUnused();
                    }
                    return;
                }
                if(!selecting){
                    selecting=true;
                    player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon()
                            .setOverrideForType(new TrackSelectionOverride(group.getMediaTrackGroup(),i)).build());
                }
                return;
            }
        }
    }
    private void recover(){
        generation++;rendering=false;selecting=false;
        LocalMergeTransaction.Recovery rule=transaction.failed();
        if(rule==LocalMergeTransaction.Recovery.PREVIOUS_MERGED){
            pendingManualMs=activeManualMs;manualMs=activeManualMs;
            phase="Önceki geçerli harici sese geri dönülüyor";
            // Post to avoid rebuilding inside a listener callback.
            handler.post(()->{if(!closed&&transaction.busy())startPending();});
        }else if(rule==LocalMergeTransaction.Recovery.ORIGINAL){
            phase="Orijinal sese geri dönülüyor · tampon gerekebilir";
            handler.post(()->{if(!closed&&!transaction.busy())restoreOriginal();});
        }else{
            phase="Ana video hatası · yeniden deneme yok";
            if(player!=null)player.setVolume(1f);
        }
    }
    private void restoreOriginal(){
        transaction.original();manualMs=0;
        try{replace(false,null,lastReadyPosition);deleteUnused();}
        catch(IOException|RuntimeException e){phase="Orijinal hazırlama başarısız";lastError="MAIN_START_ERROR / "+e.getClass().getSimpleName();}
    }
    private void original(){
        if(player==null)return;
        generation++;rendering=false;
        if(player.getPlaybackState()==Player.STATE_READY)lastReadyPosition=player.getCurrentPosition();
        transaction.original();phase="Orijinal video";restoreOriginal();
    }
    private void testBadPreflight(){
        if(player==null||closed||rendering||transaction.busy())return;
        File bad=new File(root,"invalid.wav");
        try{
            try(FileOutputStream out=new FileOutputStream(bad)){out.write(new byte[]{1,2,3,4});}
            LocalMergeSignal.read(bad);
            phase="Beklenmeyen ön kontrol sonucu (değişiklik yok)";
        }catch(IOException invalid){phase="Bozuk sentetik biçim ön kontrolde reddedildi · kaynak değişmedi";}
        finally{bad.delete();}
    }
    private void deleteUnused(){
        File[] files=root.listFiles();if(files==null)return;
        for(File f:files)if(f.getName().startsWith("render-")&&!f.getName().equals(transaction.active())&&!f.getName().equals(transaction.pending()))f.delete();
    }
    private final Player.Listener listener=new Player.Listener(){
        @Override public void onTracksChanged(Tracks tracks){select(tracks);}
        @Override public void onPlaybackStateChanged(int state){
            if(state==Player.STATE_READY){
                if(transaction.busy())select(player.getCurrentTracks());
                else lastReadyPosition=player.getCurrentPosition();
                if(restoringSession&&!transaction.busy()){restoringSession=false;handler.post(()->requestManual(manualMs));}
            }
        }
        @Override public void onPlayerError(PlaybackException e){
            Throwable cause=e.getCause();
            lastError=(transaction.active()!=null||transaction.busy()?"BİRLEŞİK":"ANA")+" / "+e.errorCode+" "+e.getErrorCodeName()+
                    " / "+(cause==null?"Neden sınıfı yok":cause.getClass().getSimpleName());
            recover();
        }
    };
    private String queryCodecs(){
        StringBuilder out=new StringBuilder("Cihazın bildirdiği decoder (passthrough garantisi değil):");
        String[] types={"audio/mp4a-latm","audio/ac3","audio/eac3","audio/vnd.dts","audio/vnd.dts.hd"};
        try{
            MediaCodecInfo[] codecs=new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos();
            for(String type:types){int n=0;for(MediaCodecInfo codec:codecs)if(!codec.isEncoder())for(String supported:codec.getSupportedTypes())if(type.equalsIgnoreCase(supported)){n++;break;}
                out.append("\n").append(type).append(": ").append(n>0?"var ("+n+")":"bildirilmedi");
            }
        }catch(RuntimeException unavailable){out.append("\nSorgu tamamlanamadı");}
        return out.toString();
    }
    private String report(){
        String measurement=fit==null?"Geçerli işaret eşleşmesi yok":String.format(Locale.ROOT,"Sentetik ölçüm: %.1f ms, oran %.6f, kalan %.1f ms",fit.delaySeconds*1000,fit.ratio,fit.residual*1000);
        long p=player==null?0:player.getCurrentPosition();
        return phase+"\n"+measurement+"\nKonum "+p+" ms · elle "+manualMs+" ms\n"+formatReport+"\n"+lastError+"\n"+codecReport+
                "\nYalnız paket içi sentetik medya. Seçilmiş parça işitilebilir çıkışı kanıtlamaz.";
    }
    private void renderStatus(){if(status!=null)status.setText(report());}
    @Override public void onPause(){
        visible=false;
        if(player!=null){resumeWhenVisible=requestedPlay;player.pause();}
        super.onPause();
    }
    @Override public void onResume(){super.onResume();visible=true;if(player!=null&&(resumeWhenVisible||requestedPlay)){resumeWhenVisible=false;play(true);}}
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        if(player!=null){out.putLong("position",player.getCurrentPosition());out.putBoolean("play",requestedPlay);
            out.putBoolean("merged",transaction.active()!=null);out.putInt("manual",activeManualMs);}
    }
    @Override public void onDestroy(){
        closed=true;generation++;handler.removeCallbacksAndMessages(null);worker.shutdownNow();
        if(playerView!=null)playerView.setPlayer(null);
        if(player!=null){player.removeListener(listener);player.release();player=null;}
        if(root!=null){File[] fs=root.listFiles();if(fs!=null)for(File f:fs)f.delete();root.delete();}
        super.onDestroy();
    }
}
