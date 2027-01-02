package com.nuvio.tv.data.repository;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.EnumMap;
import java.util.Map;
import java.util.Collections;
import com.nuvio.tv.data.repository.LocalSeriesMetadataIndex.*;

/** Metadata-only adapter for the personal-library dialog. Never resolves or returns media locations. */
public final class LocalSeriesLibraryMetadata {
    private static final int MAX_BYTES = 1024 * 1024;
    private static final int MAX_RECORDS = 5000;
    public static final String HEADER = "ARC_LOCAL_SERIES_V1";

    public enum State {
        NO_COLLECTION, COLLECTION_READY, IMPORT_REJECTED,
        MATCHED_SERIES, MATCHED_EPISODE, IDENTITY_NOT_FOUND,
        IDENTITY_AMBIGUOUS, IDENTITY_CONFLICT, EPISODE_MISMATCH,
        INVALID_QUERY, MISSING_YEAR, NOT_APPLICABLE
    }

    /** Only fixed status values and counts can leave the local diagnostic dialog. */
    public static final class Diagnostic {
        public final State state;
        public final int seriesCount;
        public final Map<State,Integer> audit;

        private Diagnostic(State state, int seriesCount, Map<State,Integer> audit) {
            this.state = state;
            this.seriesCount = seriesCount;
            EnumMap<State,Integer> copy = new EnumMap<>(State.class);
            copy.putAll(audit);
            this.audit = Collections.unmodifiableMap(copy);
        }

        public static Diagnostic empty() {
            return new Diagnostic(State.NO_COLLECTION,0,Collections.emptyMap());
        }
    }


    private static final class Snapshot {
        final LocalSeriesMetadataIndex index;
        final int seriesCount;
        Snapshot(LocalSeriesMetadataIndex index, int seriesCount) {
            this.index=index; this.seriesCount=seriesCount;
        }
    }

    /** User-supplied metadata is session-only. An invalid replacement clears prior state. */
    public static final class Session {
        private Snapshot snapshot;
        private Diagnostic diagnostic = Diagnostic.empty();

        public Diagnostic diagnostic() { return diagnostic; }
        public boolean hasCollection() { return snapshot != null; }
        public Diagnostic clear() {
            snapshot=null;
            return diagnostic=Diagnostic.empty();
        }

        /** The caller owns the stream and supplies it solely via the local document picker. */
        public Diagnostic importCollection(InputStream input) {
            snapshot=null;
            try {
                if (input==null) throw new IOException("Missing document");
                snapshot=read(input);
                return set(State.COLLECTION_READY);
            } catch (IOException | IllegalArgumentException | SecurityException rejected) {
                return set(State.IMPORT_REJECTED);
            }
        }

        public Diagnostic query(String title, String year, String season, String episode) {
            return set(match(title,year,season,episode,null,null,null));
        }

        /** Explicitly supplied already-present personal-series previews; no repository call. */
        public Diagnostic queryPreview(Preview item) {
            return set(matchPreview(item));
        }

        public Diagnostic auditPreviews(List<Preview> items) {
            if (snapshot==null) return set(State.NO_COLLECTION);
            EnumMap<State,Integer> counts=new EnumMap<>(State.class);
            for (Preview item : items) {
                State status=matchPreview(item);
                if (status==State.NOT_APPLICABLE) continue;
                Integer old=counts.get(status);
                counts.put(status,old==null?1:old+1);
            }
            return diagnostic=new Diagnostic(State.COLLECTION_READY,snapshot.seriesCount,counts);
        }

        private State matchPreview(Preview item) {
            if (item==null || !isSeries(item.type)) return State.NOT_APPLICABLE;
            if (snapshot==null) return State.NO_COLLECTION;
            String year=previewYear(item.releaseInfo);
            if (year==null) return State.MISSING_YEAR;
            return match(item.title,year,item.season,item.episode,item.imdbId,item.tmdbId,previewKind(item.type));
        }

        private State match(String name,String year,String season,String episode,String expectedImdb,String expectedTmdb,Kind kind) {
            if (snapshot==null) return State.NO_COLLECTION;
            try {
                int y=number(year);
                Query q = new Query(name,y,kind,new ExternalIds(optionalId(expectedImdb),optionalId(expectedTmdb)));
                boolean hasSeason=season!=null&&!season.isEmpty();
                boolean hasEpisode=episode!=null&&!episode.isEmpty();
                if (hasSeason!=hasEpisode) return State.INVALID_QUERY;
                Result result=hasSeason?snapshot.index.findEpisode(q,number(season),number(episode)):
                        snapshot.index.findSeries(q);
                return State.valueOf(result.status.name());
            } catch (IllegalArgumentException invalid) {
                return State.INVALID_QUERY;
            }
        }

        private Diagnostic set(State state) {
            return diagnostic=new Diagnostic(state,snapshot==null?0:snapshot.seriesCount,Collections.emptyMap());
        }
    }

    public static final class Preview {
        public final String type,title,releaseInfo,imdbId,tmdbId,season,episode;
        public Preview(String type,String title,String releaseInfo,String imdbId) {
            this(type,title,releaseInfo,imdbId,null,null,null);
        }
        public Preview(String type,String title,String releaseInfo,String imdbId,String tmdbId,String season,String episode) {
            this.type=type; this.title=title; this.releaseInfo=releaseInfo; this.imdbId=imdbId;
            this.tmdbId=tmdbId; this.season=season; this.episode=episode;
        }
    }

    public static boolean isSeries(String type) {
        return "series".equalsIgnoreCase(type)||"tv".equalsIgnoreCase(type)||"show".equalsIgnoreCase(type)||"tvshow".equalsIgnoreCase(type)
                || previewKind(type)==Kind.ANIMATION;
    }

    private static Kind previewKind(String type) {
        return "anime".equalsIgnoreCase(type) || "animation".equalsIgnoreCase(type)
            ? Kind.ANIMATION : null;
    }

    private static String optionalId(String s) { return s==null || s.isEmpty() ? null : s; }

    /** The starting year of an explicit release-year range, never a guess from filenames. */
    private static String previewYear(String value) {
        if (value==null) return null;
        String v=value.trim();
        java.util.regex.Matcher match=java.util.regex.Pattern
                .compile("^([0-9]{4})(?:\\s*[-–—]\\s*([0-9]{4})?)?$").matcher(v);
        if (!match.matches()) return null;
        int start=Integer.parseInt(match.group(1));
        if (start<1870 || start>2100) return null;
        if (match.group(2)!=null) {
            int end=Integer.parseInt(match.group(2));
            if (end<start || end>2100) return null;
        }
        return match.group(1);
    }

    private static Snapshot read(InputStream input) throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        byte[] buffer=new byte[8192];
        int read;
        while ((read=input.read(buffer))!=-1) {
            if (read==0) throw new IOException("No input progress");
            if (bytes.size()+read>MAX_BYTES) throw new IOException("Metadata limit");
            bytes.write(buffer,0,read);
        }
        String document=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes.toByteArray())).toString();
        List<Series> series=new ArrayList<>();
        List<Season> seasons=new ArrayList<>();
        List<Episode> episodes=new ArrayList<>();
        try (BufferedReader reader=new BufferedReader(new StringReader(document))) {
            String first=reader.readLine();
            if (first==null || !(HEADER.equals(first)||("\ufeff"+HEADER).equals(first)))
                throw new IllegalArgumentException("Invalid metadata header");
            int total=0;
            for (String line; (line=reader.readLine())!=null;) {
                if (line.isEmpty()) continue;
                if (++total>MAX_RECORDS) throw new IllegalArgumentException("Record limit");
                String[] row=line.split("\\t",-1);
                switch (row[0]) {
                    case "SERIES":
                        if (row.length<8||row.length>136) throw new IllegalArgumentException("Invalid series row");
                        series.add(new Series(row[1],ids(row[4],row[5]),Kind.valueOf(row[2]),number(row[3]),
                                row[6],optional(row[7]),Arrays.asList(row).subList(8,row.length)));
                        break;
                    case "SEASON":
                        if (row.length!=6) throw new IllegalArgumentException("Invalid season row");
                        seasons.add(new Season(row[1],row[2],ids(row[4],row[5]),number(row[3])));
                        break;
                    case "EPISODE":
                        if (row.length!=7) throw new IllegalArgumentException("Invalid episode row");
                        episodes.add(new Episode(row[1],row[2],row[3],ids(row[5],row[6]),number(row[4])));
                        break;
                    default: throw new IllegalArgumentException("Unknown record type");
                }
            }
        }
        if (series.isEmpty()) throw new IllegalArgumentException("Empty collection");
        return new Snapshot(new LocalSeriesMetadataIndex(series,seasons,episodes),series.size());
    }

    private static String optional(String s) { return s.isEmpty()?null:s; }
    private static ExternalIds ids(String imdb,String tmdb) { return new ExternalIds(optional(imdb),optional(tmdb)); }
    private static int number(String value) {
        if (value==null||!value.matches("0|[1-9][0-9]{0,3}")) throw new IllegalArgumentException("Invalid number");
        return Integer.parseInt(value);
    }
}
