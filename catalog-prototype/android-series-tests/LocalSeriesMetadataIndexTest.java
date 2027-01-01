package com.nuvio.tv.data.repository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import com.nuvio.tv.data.repository.LocalSeriesMetadataIndex.*;

/** Run on a JDK with the production helper; fixtures are entirely synthetic. */
public final class LocalSeriesMetadataIndexTest {
    private static int passed;
    private static ExternalIds ids(String imdb, String tmdb) { return new ExternalIds(imdb, tmdb); }
    private static ExternalIds none() { return ids(null,null); }
    private static Query q(String title,int year) { return new Query(title,year); }
    private static void check(String name,boolean result) {
        if (!result) throw new AssertionError(name);
        passed++;
        System.out.println("PASS " + name);
    }
    private static void rejects(String name,Runnable action) {
        try { action.run(); }
        catch (IllegalArgumentException expected) { check(name,true); return; }
        throw new AssertionError("Accepted invalid data: "+name);
    }
    private static boolean empty(Result result,Status status) {
        return result.status == status && result.series == null && result.season == null && result.episode == null;
    }
    public static void main(String[] args) {
        List<String> aliases = new ArrayList<>(Arrays.asList("Işık Ormanı", "Luminous Wood", "IŞIK-ORMANI"));
        Series animation = new Series("animated",ids("tt9895101","81001"),Kind.ANIMATION,2014,
                "Forest of Light","Işık Vadisi",aliases);
        Series normal = new Series("normal",ids("tt9895102","81002"),Kind.SERIES,2014,
                "The Quiet Station","Sessiz İstasyon",Arrays.asList("Işık Vadisi","Quiet Station"));
        Series remake = new Series("remake",ids("tt9895103","81003"),Kind.ANIMATION,2024,
                "Forest of Light","Işık Vadisi",Collections.emptyList());
        Series collision = new Series("collision",none(),Kind.ANIMATION,2014,
                "Other Lights","Başka Öykü",Arrays.asList("Lümînous Wood"));
        Season a0 = new Season("animated-0","animated",ids("tt9895200","81001"),0);
        Season a1 = new Season("animated-1","animated",ids("tt9895201","82001"),1);
        Season a2 = new Season("animated-2","animated",ids(null,"82002"),2);
        Season n1 = new Season("normal-1","normal",ids(null,"83001"),1);
        Episode e0 = new Episode("animated-0-1","animated","animated-0",ids("tt9895300","81001"),1);
        Episode e1 = new Episode("animated-1-1","animated","animated-1",ids("tt9895301","84001"),1);
        Episode e5 = new Episode("animated-2-5","animated","animated-2",ids("tt9895305","84005"),5);
        Episode nEpisode = new Episode("normal-1-1","normal","normal-1",ids("tt9895311","85001"),1);
        List<Series> series = new ArrayList<>(Arrays.asList(animation,normal,remake,collision));
        List<Season> seasons = new ArrayList<>(Arrays.asList(a0,a1,a2,n1));
        List<Episode> episodes = new ArrayList<>(Arrays.asList(e0,e1,e5,nEpisode));
        LocalSeriesMetadataIndex index = new LocalSeriesMetadataIndex(series,seasons,episodes);

        check("animated original title",index.findSeries(q("Forest of Light",2014)).series == animation);
        check("normal Turkish title",index.findSeries(q("SESSIZ ISTASYON",2014)).series == normal);
        check("normal original title",index.findSeries(q("The Quiet Station",2014)).series == normal);
        check("normalized duplicate aliases not ambiguous",index.findSeries(q("isik ormani",2014)).series == animation);
        check("publication year distinguishes remakes",index.findSeries(q("Forest of Light",2024)).series == remake);
        check("no fuzzy year fallback",empty(index.findSeries(q("Forest of Light",2015)),Status.IDENTITY_NOT_FOUND));
        check("no substring match",empty(index.findSeries(q("Forest",2014)),Status.IDENTITY_NOT_FOUND));
        check("unknown title",empty(index.findSeries(q("Unknown Collection",2014)),Status.IDENTITY_NOT_FOUND));
        check("same Turkish title and year ambiguous",empty(index.findSeries(q("Işık Vadisi",2014)),Status.IDENTITY_AMBIGUOUS));
        check("normalization collision ambiguous",empty(index.findSeries(q("Luminous Wood",2014)),Status.IDENTITY_AMBIGUOUS));
        check("explicit kind disambiguates",index.findSeries(new Query("Işık Vadisi",2014,Kind.ANIMATION,null)).series == animation);
        check("explicit correct series IDs disambiguate",index.findSeries(new Query("Işık Vadisi",2014,null,ids("tt9895102","81002"))).series == normal);
        check("explicit IDs disagree",empty(index.findSeries(new Query("Işık Vadisi",2014,null,ids("tt9895101","81002"))),Status.IDENTITY_CONFLICT));
        check("IDs cannot override wrong name",empty(index.findSeries(new Query("Quiet Station",2014,null,ids("tt9895101","81001"))),Status.IDENTITY_CONFLICT));
        check("IDs cannot override wrong year",empty(index.findSeries(new Query("Forest of Light",2015,null,ids("tt9895101","81001"))),Status.IDENTITY_NOT_FOUND));
        check("episode IMDb cannot select series",empty(index.findSeries(new Query("Forest of Light",2014,null,ids("tt9895301",null))),Status.IDENTITY_CONFLICT));
        check("episode evidence cannot resolve ambiguous series",empty(index.findEpisode(q("Işık Vadisi",2014),1,1,null,ids("tt9895301",null)),Status.IDENTITY_AMBIGUOUS));
        Result special=index.findEpisode(q("Forest of Light",2014),0,1,ids("tt9895200","81001"),ids("tt9895300","81001"));
        check("season zero and typed TMDB namespace overlap",special.status==Status.MATCHED_EPISODE && special.series==animation && special.season==a0 && special.episode==e0);
        Result regular=index.findEpisode(q("Forest of Light",2014),2,5);
        check("correct season and episode",regular.status==Status.MATCHED_EPISODE && regular.series==animation && regular.season==a2 && regular.episode==e5);
        check("normal series episode",index.findEpisode(q("Quiet Station",2014),1,1).episode==nEpisode);
        check("no episode fallback across seasons",empty(index.findEpisode(q("Forest of Light",2014),1,5),Status.EPISODE_MISMATCH));
        check("missing season",empty(index.findEpisode(q("Forest of Light",2014),8,1),Status.EPISODE_MISMATCH));
        check("wrong season identity",empty(index.findEpisode(q("Forest of Light",2014),1,1,ids(null,"82002"),null),Status.EPISODE_MISMATCH));
        check("wrong episode identity",empty(index.findEpisode(q("Forest of Light",2014),1,1,null,ids("tt9895305","84005")),Status.EPISODE_MISMATCH));
        check("season IMDb not accepted as episode IMDb",empty(index.findEpisode(q("Forest of Light",2014),1,1,null,ids("tt9895201",null)),Status.EPISODE_MISMATCH));
        check("series TMDB not accepted as a different episode TMDB",empty(index.findEpisode(q("Forest of Light",2014),1,1,null,ids(null,"81001")),Status.EPISODE_MISMATCH));
        aliases.clear(); series.clear(); seasons.clear(); episodes.clear();
        check("immutable snapshot after caller list modification",index.findEpisode(q("Işık Ormanı",2014),1,1).episode==e1);
        check("absent external identity supports local episode",new LocalSeriesMetadataIndex(
                Arrays.asList(new Series("local",none(),Kind.SERIES,2020,"Local Story",null,Collections.emptyList())),
                Arrays.asList(new Season("local-s","local",none(),0)),
                Arrays.asList(new Episode("local-e","local","local-s",none(),1)))
                .findEpisode(q("Local Story",2020),0,1).status==Status.MATCHED_EPISODE);

        rejects("zero IMDb rejected",()->ids("tt0000000",null));
        rejects("noncanonical IMDb rejected",()->ids("tt01234567",null));
        rejects("zero TMDB rejected",()->ids(null,"0"));
        rejects("out of range TMDB rejected",()->ids(null,"1000000000"));
        rejects("negative season rejected",()->new Season("s","animated",none(),-1));
        rejects("large season rejected",()->new Season("s","animated",none(),10000));
        rejects("zero episode rejected",()->new Episode("e","animated","animated-1",none(),0));
        rejects("large episode rejected",()->new Episode("e","animated","animated-1",none(),10000));
        rejects("invalid query year rejected",()->q("Forest of Light",3000));
        rejects("empty normalized title rejected",()->q(" - ",2014));
        rejects("control character rejected",()->q("Forest\nLight",2014));
        rejects("duplicate series local ID rejected",()->new LocalSeriesMetadataIndex(
                Arrays.asList(animation,animation),Collections.emptyList(),Collections.emptyList()));
        rejects("duplicate series TMDB rejected",()->new LocalSeriesMetadataIndex(
                Arrays.asList(animation,new Series("new",ids(null,"81001"),Kind.SERIES,2017,"Another",null,Collections.emptyList())),
                Collections.emptyList(),Collections.emptyList()));
        rejects("duplicate IMDb across kinds rejected",()->new LocalSeriesMetadataIndex(
                Arrays.asList(animation),Arrays.asList(new Season("bad","animated",ids("tt9895101",null),1)),Collections.emptyList()));
        rejects("missing parent series rejected",()->new LocalSeriesMetadataIndex(
                Arrays.asList(animation),Arrays.asList(n1),Collections.emptyList()));
        rejects("wrong episode parent rejected",()->new LocalSeriesMetadataIndex(
                Arrays.asList(animation,normal),Arrays.asList(a1,n1),
                Arrays.asList(new Episode("bad","normal","animated-1",none(),1))));
        rejects("duplicate season ordinal rejected",()->new LocalSeriesMetadataIndex(
                Arrays.asList(animation),Arrays.asList(a1,new Season("duplicate","animated",none(),1)),Collections.emptyList()));
        rejects("duplicate episode ordinal rejected",()->new LocalSeriesMetadataIndex(
                Arrays.asList(animation),Arrays.asList(a1),Arrays.asList(e1,new Episode("duplicate","animated","animated-1",none(),1))));
        rejects("duplicate episode typed ID rejected",()->new LocalSeriesMetadataIndex(
                Arrays.asList(animation),Arrays.asList(a1),Arrays.asList(e1,new Episode("duplicate","animated","animated-1",ids(null,"84001"),2))));
        rejects("query episode zero rejected",()->index.findEpisode(q("Forest of Light",2014),1,0));
        System.out.println("TOTAL "+passed+" passed");
    }
}
