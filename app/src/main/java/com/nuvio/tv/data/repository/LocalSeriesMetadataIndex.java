package com.nuvio.tv.data.repository;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Read-only metadata index for an explicitly supplied, authorized personal collection.
 * No I/O, remote lookup, playback, provider resolution, or film-index dependency.
 */
public final class LocalSeriesMetadataIndex {
    public enum Kind { SERIES, ANIMATION }
    public enum Status {
        MATCHED_SERIES, MATCHED_EPISODE, IDENTITY_NOT_FOUND,
        IDENTITY_AMBIGUOUS, IDENTITY_CONFLICT, EPISODE_MISMATCH
    }

    /** IMDb is globally unique; TMDB is scoped to the record's kind (series/season/episode). */
    public static final class ExternalIds {
        public final String imdb;
        public final String tmdb;

        public ExternalIds(String imdb, String tmdb) {
            if (imdb != null && (!imdb.matches("tt[0-9]{7,9}") ||
                    imdb.equals("tt0000000") || (imdb.length() > 9 && imdb.charAt(2) == '0'))) {
                throw invalid("Invalid IMDb identity");
            }
            if (tmdb != null && !tmdb.matches("[1-9][0-9]{0,8}")) {
                throw invalid("Invalid TMDB identity");
            }
            this.imdb = imdb;
            this.tmdb = tmdb;
        }

        private boolean matches(ExternalIds actual) {
            return (imdb == null || imdb.equals(actual.imdb)) &&
                    (tmdb == null || tmdb.equals(actual.tmdb));
        }
    }

    public static final class Series {
        public final String localId;
        public final ExternalIds ids;
        public final Kind kind;
        public final int releaseYear;
        public final String originalTitle;
        public final String turkishTitle;
        public final List<String> alternatives;

        public Series(String localId, ExternalIds ids, Kind kind, int releaseYear,
                      String originalTitle, String turkishTitle, Collection<String> alternatives) {
            this.localId = key(localId);
            this.ids = required(ids, "Missing series IDs");
            this.kind = required(kind, "Missing series kind");
            this.releaseYear = year(releaseYear);
            this.originalTitle = title(originalTitle);
            this.turkishTitle = turkishTitle == null ? null : title(turkishTitle);
            required(alternatives, "Missing alternatives collection");
            if (alternatives.size() > 128) throw invalid("Too many alternative titles");
            List<String> copy = new ArrayList<>();
            for (String item : alternatives) copy.add(title(item));
            this.alternatives = Collections.unmodifiableList(copy);
        }

        private Set<String> normalizedTitles() {
            Set<String> values = new HashSet<>();
            values.add(normalize(originalTitle));
            if (turkishTitle != null) values.add(normalize(turkishTitle));
            for (String alias : alternatives) values.add(normalize(alias));
            return values;
        }
    }

    public static final class Season {
        public final String localId, seriesLocalId;
        public final ExternalIds ids;
        public final int number;

        public Season(String localId, String seriesLocalId, ExternalIds ids, int number) {
            this.localId = key(localId);
            this.seriesLocalId = key(seriesLocalId);
            this.ids = required(ids, "Missing season IDs");
            this.number = season(number);
        }
    }

    public static final class Episode {
        public final String localId, seriesLocalId, seasonLocalId;
        public final ExternalIds ids;
        public final int number;

        public Episode(String localId, String seriesLocalId, String seasonLocalId,
                       ExternalIds ids, int number) {
            this.localId = key(localId);
            this.seriesLocalId = key(seriesLocalId);
            this.seasonLocalId = key(seasonLocalId);
            this.ids = required(ids, "Missing episode IDs");
            this.number = episode(number);
        }
    }

    /** Optional explicit kind and series IDs can disambiguate, but never override title/year. */
    public static final class Query {
        public final String title;
        public final int releaseYear;
        public final Kind kind;
        public final ExternalIds expectedSeriesIds;

        public Query(String title, int releaseYear, Kind kind, ExternalIds expectedSeriesIds) {
            this.title = title(title);
            this.releaseYear = year(releaseYear);
            this.kind = kind;
            this.expectedSeriesIds = expectedSeriesIds;
        }

        public Query(String title, int releaseYear) {
            this(title, releaseYear, null, null);
        }
    }

    /** Failed/ambiguous matches deliberately contain no result identities. */
    public static final class Result {
        public final Status status;
        public final Series series;
        public final Season season;
        public final Episode episode;

        private Result(Status status, Series series, Season season, Episode episode) {
            this.status = status;
            this.series = series;
            this.season = season;
            this.episode = episode;
        }
    }

    private final Map<String, List<Series>> byTitleYear = new HashMap<>();
    private final Map<String, Season> seasonsByOrdinal = new HashMap<>();
    private final Map<String, Episode> episodesByOrdinal = new HashMap<>();

    /**
     * Builds a snapshot from typed metadata only. Any invalid or conflicting record rejects
     * the whole snapshot. The caller can retain its previous verified snapshot.
     */
    public LocalSeriesMetadataIndex(Collection<Series> series,
                                    Collection<Season> seasons,
                                    Collection<Episode> episodes) {
        Map<String, Series> seriesById = new HashMap<>();
        Map<String, Season> seasonsById = new HashMap<>();
        Set<String> episodeKeys = new HashSet<>();
        Set<String> allImdb = new HashSet<>();
        Set<String> seriesTmdb = new HashSet<>(), seasonTmdb = new HashSet<>(), episodeTmdb = new HashSet<>();
        for (Series item : required(series, "Missing series collection")) {
            required(item, "Null series");
            uniquePut(seriesById, item.localId, item, "Duplicate series local ID");
            uniqueIds(item.ids, allImdb, seriesTmdb);
            for (String name : item.normalizedTitles()) {
                String lookup = titleYear(name, item.releaseYear);
                List<Series> matches = byTitleYear.get(lookup);
                if (matches == null) {
                    matches = new ArrayList<>();
                    byTitleYear.put(lookup, matches);
                }
                matches.add(item);
            }
        }
        for (Season item : required(seasons, "Missing season collection")) {
            required(item, "Null season");
            if (!seriesById.containsKey(item.seriesLocalId)) throw invalid("Missing season's series");
            uniquePut(seasonsById, item.localId, item, "Duplicate season local ID");
            uniqueIds(item.ids, allImdb, seasonTmdb);
            uniquePut(seasonsByOrdinal, ordinal(item.seriesLocalId, item.number),
                    item, "Duplicate season ordinal");
        }
        for (Episode item : required(episodes, "Missing episode collection")) {
            required(item, "Null episode");
            Season parent = seasonsById.get(item.seasonLocalId);
            if (parent == null || !parent.seriesLocalId.equals(item.seriesLocalId)) {
                throw invalid("Episode parent mismatch");
            }
            if (!episodeKeys.add(item.localId)) throw invalid("Duplicate episode local ID");
            uniqueIds(item.ids, allImdb, episodeTmdb);
            uniquePut(episodesByOrdinal, ordinal(item.seasonLocalId, item.number),
                    item, "Duplicate episode ordinal");
        }
    }

    public Result findSeries(Query query) {
        required(query, "Missing query");
        List<Series> candidates = byTitleYear.get(titleYear(normalize(query.title), query.releaseYear));
        if (candidates == null) return failure(Status.IDENTITY_NOT_FOUND);
        Series selected = null;
        for (Series item : candidates) {
            if (query.kind != null && item.kind != query.kind) continue;
            if (query.expectedSeriesIds != null && !query.expectedSeriesIds.matches(item.ids)) continue;
            if (selected != null) return failure(Status.IDENTITY_AMBIGUOUS);
            selected = item;
        }
        return selected == null ? failure(Status.IDENTITY_CONFLICT) :
                new Result(Status.MATCHED_SERIES, selected, null, null);
    }

    /**
     * Matches an episode only beneath a uniquely selected series and a verified season ordinal.
     * Optional season and episode identifiers are compared only in their own namespaces.
     * Episode IDs are intentionally never used to choose a series.
     */
    public Result findEpisode(Query query, int seasonNumber, int episodeNumber,
                              ExternalIds expectedSeasonIds, ExternalIds expectedEpisodeIds) {
        season(seasonNumber);
        episode(episodeNumber);
        Result found = findSeries(query);
        if (found.status != Status.MATCHED_SERIES) return found;
        Season selectedSeason = seasonsByOrdinal.get(ordinal(found.series.localId, seasonNumber));
        if (selectedSeason == null || (expectedSeasonIds != null &&
                !expectedSeasonIds.matches(selectedSeason.ids))) return failure(Status.EPISODE_MISMATCH);
        Episode selectedEpisode = episodesByOrdinal.get(ordinal(selectedSeason.localId, episodeNumber));
        if (selectedEpisode == null || (expectedEpisodeIds != null &&
                !expectedEpisodeIds.matches(selectedEpisode.ids))) return failure(Status.EPISODE_MISMATCH);
        return new Result(Status.MATCHED_EPISODE, found.series, selectedSeason, selectedEpisode);
    }

    public Result findEpisode(Query query, int seasonNumber, int episodeNumber) {
        return findEpisode(query, seasonNumber, episodeNumber, null, null);
    }

    private static Result failure(Status status) { return new Result(status, null, null, null); }

    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT)
                .replace('\u0131','i').replaceAll("\\p{M}+", "")
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim().replaceAll(" +", " ");
    }

    private static String title(String value) {
        if (value == null || value.length() > 300 || value.matches("(?s).*\\p{C}.*") ||
                normalize(value).isEmpty()) throw invalid("Invalid metadata title");
        return value;
    }

    private static String titleYear(String name, int releaseYear) { return releaseYear + "\u0000" + name; }
    private static String ordinal(String owner, int number) { return owner + "\u0000" + number; }

    private static String key(String value) {
        if (value == null || !value.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,99}")) throw invalid("Invalid local ID");
        return value;
    }

    private static int year(int value) {
        if (value < 1870 || value > 2100) throw invalid("Invalid publication year");
        return value;
    }

    private static int season(int value) {
        if (value < 0 || value > 9999) throw invalid("Invalid season ordinal");
        return value;
    }

    private static int episode(int value) {
        if (value < 1 || value > 9999) throw invalid("Invalid episode ordinal");
        return value;
    }

    private static void uniqueIds(ExternalIds ids, Set<String> globalImdb, Set<String> typedTmdb) {
        if (ids.imdb != null && !globalImdb.add(ids.imdb)) throw invalid("Duplicate IMDb identity");
        if (ids.tmdb != null && !typedTmdb.add(ids.tmdb)) throw invalid("Duplicate typed TMDB identity");
    }

    private static <T> void uniquePut(Map<String,T> map, String key, T value, String error) {
        if (map.containsKey(key)) throw invalid(error);
        map.put(key,value);
    }

    private static <T> T required(T value, String error) {
        if (value == null) throw invalid(error);
        return value;
    }

    private static IllegalArgumentException invalid(String error) {
        return new IllegalArgumentException(error);
    }
}
