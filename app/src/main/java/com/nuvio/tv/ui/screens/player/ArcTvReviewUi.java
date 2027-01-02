package com.nuvio.tv.ui.screens.player;

/** Pure UI/diagnostic policy. Never grants access, retries a request or changes playback. */
public final class ArcTvReviewUi {
    private ArcTvReviewUi() {}
    public static int eligibleCount(boolean[] eligible) {
        int n=0; for (boolean e:eligible) if(e) n++; return n;
    }
    public static boolean toggle(boolean[] eligible, boolean[] selected) {
        if (eligible.length != selected.length) throw new IllegalArgumentException("shape");
        boolean select=false;
        for(int i=0;i<eligible.length;i++) if(eligible[i] && !selected[i]) select=true;
        for(int i=0;i<eligible.length;i++) if(eligible[i]) selected[i]=select;
        return select;
    }
    // List indices [0,n), positive n, negative n+1, optional neutral n+2.
    public static int move(int at,int n,int key,int previous) {
        if(n<=0) return at;
        int row=Math.max(0,Math.min(n-1,previous));
        if(at<n) {
            if(key==19) return Math.max(0,at-1);
            if(key==20) return at+1;
            if(key==22) return n;
            return at;
        }
        if(key==19) return row;
        if(key==21) return Math.min(n+2,at+1);
        if(key==22) return Math.max(n,at-1);
        return at;
    }
    public static String type(String type) {
        if("movie".equals(type)) return "film";
        if("series".equals(type)||"tv".equals(type)||"show".equals(type)) return "dizi";
        if("animation".equals(type)||"anime".equals(type)) return "animasyon/anime";
        return "belirsiz";
    }
    public static String terminal(String reason, int tried, int total, boolean retryAllowed, int remaining) {
        String status;
        if(reason==null) status="İptal veya oturum değişti";
        else if(reason.contains("HTTP 401")||reason.contains("HTTP 403")) status="İzin/HTTP reddi";
        else if(reason.contains("HTTP 429")) status="Hız sınırı";
        else if(reason.contains("HTTP 404")) status="Aday bulunamadı (HTTP 404)";
        else if(reason.contains("Zaman aşımı")) status="Aday zaman aşımı";
        else if(reason.contains("3003")) status="Desteklenmeyen kapsayıcı (3003)";
        else if(reason.contains("doğrulanamadı")||reason.contains("Ses parçası yok")) status="Ses doğrulanamadı";
        else status="Aday hatası veya durdurma";
        if(tried>0&&total>=tried) status += " · Deneme "+tried+"/"+total;
        if(!retryAllowed) status += " · Devam koşulu yok";
        else if(remaining==0) status += " · Uygun kalan aday yok";
        return status;
    }
}
