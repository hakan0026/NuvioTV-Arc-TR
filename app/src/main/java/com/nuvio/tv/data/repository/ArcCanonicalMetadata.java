package com.nuvio.tv.data.repository;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Metadata-only validation. No network selection, media locations or access grants. */
public final class ArcCanonicalMetadata {
    private ArcCanonicalMetadata() {}
    public enum Kind { FILM, SERIES, UNKNOWN }
    public enum State {
        TYPE_UNKNOWN, TYPE_CONFLICT, YEAR_CONFLICT, ORDINAL_INVALID, EPISODE_CONFLICT,
        CACHE_MISSING, IDENTITY_CONFLICT, IDENTITY_UNVERIFIED, EPISODE_UNVERIFIED, VERIFIED
    }
    private static final Pattern YEAR=Pattern.compile("^([0-9]{4})(?:\\s*[-–—]\\s*([0-9]{4})?)?$");
    private static final Pattern ROOT=Pattern.compile(
        "^(tt[0-9]{7,9}|tmdb:(?:(?:tv|movie):)?[1-9][0-9]{0,8})(?:[:/]([0-9]{1,4})[:/]([1-9][0-9]{0,3}))?$");
    public static Kind kind(String type) {
        String t=type==null?"":type.trim().toLowerCase(Locale.ROOT);
        switch(t) {
            case "movie": return Kind.FILM;
            case "series": case "tv": case "show": case "tvshow": case "anime": case "animation": return Kind.SERIES;
            default:return Kind.UNKNOWN;
        }
    }
    public static boolean animation(String type, String[] genres) {
        if ("anime".equalsIgnoreCase(type)||"animation".equalsIgnoreCase(type)) return true;
        if(genres!=null) for(String g:genres) if(g!=null) {
            String s=g.trim().toLowerCase(Locale.ROOT);
            if(s.equals("animation")||s.equals("animasyon")||s.equals("anime")) return true;
        }
        return false;
    }
    public static String startYear(String value) {
        if(value==null) return null;
        Matcher m=YEAR.matcher(value.trim());
        if(!m.matches()) return null;
        int y=Integer.parseInt(m.group(1));
        if(y<1870||y>2100) return null;
        if(m.group(2)!=null) {
            int end=Integer.parseInt(m.group(2));
            if(end<y||end>2100) return null;
        }
        return m.group(1);
    }
    private static String root(String value,Kind kind) {
        if(value==null) return null;
        String v=value.trim().toLowerCase(Locale.ROOT);
        Matcher m=ROOT.matcher(v);
        if(!m.matches()||m.group(1).equals("tt0000000")) return null;
        String r=m.group(1);
        if(r.startsWith("tt")&&r.length()>9&&r.charAt(2)=='0')return null;
        if(r.startsWith("tmdb:tv:")&&kind!=Kind.SERIES||r.startsWith("tmdb:movie:")&&kind!=Kind.FILM)return null;
        return r.replace("tmdb:tv:","tmdb:").replace("tmdb:movie:","tmdb:");
    }
    private static boolean sameNamespace(String a,String b) {
        return a!=null&&b!=null&&(a.startsWith("tt")==b.startsWith("tt"));
    }
    private static Matcher compound(String id) {
        return ROOT.matcher(id==null?"":id.trim().toLowerCase(Locale.ROOT));
    }
    public static boolean validOrdinal(Integer season,Integer episode) {
        return season!=null&&episode!=null&&season>=0&&season<=9999&&episode>=1&&episode<=9999;
    }
    /**
     * Compare the already-cached record with the actual player request. A standalone episode
     * identifier is not a series identifier. Unknown cross-namespace mappings are not guessed.
     */
    public static State check(String contentType,String requestType,String parentId,String requestId,
                              String cachedType,String cachedId,String cachedImdb,String contentYear,
                              String cachedYear,Integer season,Integer episode,int matchingOrdinals,
                              String cachedEpisodeId,String cachedEpisodeImdb) {
        Kind k=kind(contentType), r=kind(requestType), c=kind(cachedType);
        if(k==Kind.UNKNOWN||r==Kind.UNKNOWN)return State.TYPE_UNKNOWN;
        if(k!=r||(c!=Kind.UNKNOWN&&c!=k))return State.TYPE_CONFLICT;
        String aYear=startYear(contentYear), bYear=startYear(cachedYear);
        if(aYear!=null&&bYear!=null&&!aYear.equals(bYear))return State.YEAR_CONFLICT;
        String p=root(parentId,k), v=root(requestId,k);
        Matcher m=compound(requestId);
        boolean hasSuffix=m.matches()&&m.group(2)!=null;
        if(k==Kind.SERIES) {
            if(!validOrdinal(season,episode))return State.ORDINAL_INVALID;
            if(hasSuffix&&(Integer.parseInt(m.group(2))!=season||Integer.parseInt(m.group(3))!=episode))
                return State.EPISODE_CONFLICT;
            if(hasSuffix&&sameNamespace(p,v)&&!p.equals(v))return State.IDENTITY_CONFLICT;
        } else if(hasSuffix||season!=null||episode!=null) return State.ORDINAL_INVALID;
        if(cachedType==null)return State.CACHE_MISSING;
        if(c==Kind.UNKNOWN)return State.TYPE_UNKNOWN;
        String ci=root(cachedId,k), imdb=root(cachedImdb,k);
        String key=k==Kind.FILM?(p!=null?p:v):(p!=null?p:hasSuffix?v:null);
        if(k==Kind.FILM&&sameNamespace(p,v)&&!p.equals(v))return State.IDENTITY_CONFLICT;
        if(sameNamespace(ci,imdb)&&!ci.equals(imdb))return State.IDENTITY_CONFLICT;
        if(sameNamespace(key,ci)&&!key.equals(ci)||sameNamespace(key,imdb)&&!key.equals(imdb))return State.IDENTITY_CONFLICT;
        boolean identity=key!=null&&(key.equals(ci)||key.equals(imdb));
        if(!identity)return State.IDENTITY_UNVERIFIED;
        if(k==Kind.FILM)return State.VERIFIED;
        if(matchingOrdinals!=1)return matchingOrdinals>1?State.EPISODE_CONFLICT:State.EPISODE_UNVERIFIED;
        if(!hasSuffix&&v!=null&&!v.equals(key)){
            String ev=root(cachedEpisodeId,k), ei=root(cachedEpisodeImdb,k);
            if(sameNamespace(v,ev)&&!v.equals(ev)||sameNamespace(v,ei)&&!v.equals(ei))return State.EPISODE_CONFLICT;
            if(!v.equals(ev)&&!v.equals(ei))return State.EPISODE_UNVERIFIED;
        }
        return State.VERIFIED;
    }
}
