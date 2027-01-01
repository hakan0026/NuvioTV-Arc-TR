package com.nuvio.tv.ui.navigation;

import java.util.List;

/** A removed/hidden drawer destination must never leave the TV without a focus target. */
public final class ArcTvNavigationPolicy {
    private ArcTvNavigationPolicy() {}

    public static String focusTarget(String selected, List<String> visible) {
        if (selected != null && !selected.isEmpty() && visible.contains(selected)) return selected;
        for (String route : visible) {
            if (route != null && !route.isEmpty()) return route;
        }
        return null;
    }
}
