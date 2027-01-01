# Personal local series metadata (offline)
This sample is fictional metadata only. It is not a media source list.
Open Library → **Yerel dizi metadata tanılama** → **Yerel metadata dosyası seç (.tsv)**. Select a local UTF-8 TSV document with the header below. Use title/year (optional season and episode) or audit already loaded personal-series previews in the media-server library tab. Results are diagnostic only: no IDs are written to catalogs, lists, provider searches or playback.
 
- Header: `ARC_LOCAL_SERIES_V1`
- Columns separated by actual tab characters, not spaces. Keep empty optional columns (no placeholders).
- SERIES: `SERIES | localId | SERIES or ANIMATION | first release year | IMDb (optional) | TMDB (optional) | original title | Turkish title (optional) | alternative title(s; optional, each its own column)`
- SEASON: `SEASON | localId | seriesLocalId | season number | IMDb (optional) | TMDB (optional)`
- EPISODE: `EPISODE | localId | seriesLocalId | seasonLocalId | episode number | IMDb (optional) | TMDB (optional)`

The pipe above merely marks column boundaries. The adjacent `local-series-sample.tsv` uses real tabs and synthetic IDs. The app rejects invalid or inconsistent snapshots, limits documents to 1 MiB and 5000 records, and retains data only while its diagnostic dialog is open. No path, access link or token belongs in the TSV.
