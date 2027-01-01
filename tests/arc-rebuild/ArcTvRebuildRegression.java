import com.nuvio.tv.ui.navigation.ArcTvNavigationPolicy;
import com.nuvio.tv.ui.screens.player.ArcLocalMergePolicy;
import com.nuvio.tv.ui.screens.player.ArcLocalMergePolicy.Reason;
import java.util.Arrays;
import java.util.Collections;

public final class ArcTvRebuildRegression {
    private static int checks;
    private static void same(Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) throw new AssertionError("expected " + expected + ", got " + actual);
        checks++;
    }
    private static Reason check(boolean authorized, boolean same, boolean drm, int v, int a, int ev, int ea,
                                String lang, long video, long audio, boolean decoder, boolean progressive) {
        return ArcLocalMergePolicy.evaluate(authorized, same, drm, v, a, ev, ea, lang, video, audio, decoder, progressive);
    }
    public static void main(String[] args) {
        same("settings", ArcTvNavigationPolicy.focusTarget("settings", Arrays.asList("home","settings")));
        same("home", ArcTvNavigationPolicy.focusTarget("hidden", Arrays.asList("home","settings")));
        same("home", ArcTvNavigationPolicy.focusTarget(null, Arrays.asList("home","settings")));
        same("settings", ArcTvNavigationPolicy.focusTarget("hidden", Arrays.asList(null,"","settings")));
        same(null, ArcTvNavigationPolicy.focusTarget("hidden", Collections.emptyList()));
        same(Reason.READY, check(true,false,false,1,1,0,1,"tur",12_000_000,12_000_000,true,true));
        same(Reason.READY, check(true,false,false,1,2,0,1,"tr-TR",12_000_000,12_250_000,true,true));
        same(Reason.NOT_AUTHORIZED_DOCUMENT, check(false,false,false,1,1,0,1,"tur",12_000_000,12_000_000,true,true));
        same(Reason.SAME_DOCUMENT, check(true,true,false,1,1,0,1,"tur",12_000_000,12_000_000,true,true));
        same(Reason.DRM, check(true,false,true,1,1,0,1,"tur",12_000_000,12_000_000,true,true));
        same(Reason.UNSUPPORTED_MEDIA, check(true,false,false,1,1,0,1,"tur",12_000_000,12_000_000,true,false));
        same(Reason.INVALID_TRACKS, check(true,false,false,1,1,1,1,"tur",12_000_000,12_000_000,true,true));
        same(Reason.INVALID_TRACKS, check(true,false,false,1,1,0,2,"tur",12_000_000,12_000_000,true,true));
        same(Reason.INVALID_TRACKS, check(true,false,false,1,0,0,1,"tur",12_000_000,12_000_000,true,true));
        same(Reason.UNVERIFIED_LANGUAGE, check(true,false,false,1,1,0,1,null,12_000_000,12_000_000,true,true));
        same(Reason.UNVERIFIED_LANGUAGE, check(true,false,false,1,1,0,1,"eng",12_000_000,12_000_000,true,true));
        same(Reason.UNVERIFIED_LANGUAGE, check(true,false,false,1,1,0,1,"trick",12_000_000,12_000_000,true,true));
        same(Reason.INCOMPATIBLE_DURATION, check(true,false,false,1,1,0,1,"tur",12_000_000,12_250_001,true,true));
        same(Reason.INCOMPATIBLE_DURATION, check(true,false,false,1,1,0,1,"tur",12_000_000,-1,true,true));
        same(Reason.UNSUPPORTED_CODEC, check(true,false,false,1,1,0,1,"tur",12_000_000,12_000_000,false,true));
        System.out.println("Arc TV rebuild: " + checks + "/" + checks + " policy checks passed");
    }
}
