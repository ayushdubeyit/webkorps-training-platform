# US Pulse

US Pulse is an authenticated shared awareness feed for employees and managers. It stores cached feed content in MySQL and uses the existing Spring Boot application, JWT security, React app, Axios client, and Flyway migrations.

## Data and refresh behavior

- Migration `V11__create_us_pulse.sql` creates the configurable city list, cached feed, per-user bookmarks, curated quiz questions/options, and quiz attempt history. It seeds the 13 metro entries listed in the original brief and clearly labeled WTP learning cards/questions.
- The existing tracker feature already owns migrations V9 and V10. Their original scripts are retained on this branch so Flyway can validate databases that have run the tracker migrations before US Pulse; V11 avoids the version collision.
- NWS weather forecasts and active alerts are fetched by the backend for each active city. The scheduled refresh interval defaults to 30 minutes. Requests are paced at approximately one request per second. Existing cached cards remain available when a source request fails; weather and alert cards are marked stale after 90 minutes without a successful refresh.
- RSS news is fetched in the backend every 6 hours by default. Only items matching the technology/corporate relevance filter are stored. Article summaries, links, and publication times come from the feed; a missing publication time remains unset. Duplicate article URLs are hashed into stable external keys.
- RSS feed URLs are configurable through `US_PULSE_NEWS_FEEDS` as a comma-separated list. The default feeds include Microsoft, Google Cloud, AWS What's New, and TechCrunch. The contact email sent in the NWS user-agent can be configured using `US_PULSE_CONTACT_EMAIL`.
- The first scheduled ingestion runs after a 60-second delay. A successful source response is required before fresh weather/alert data is reported. This page is an awareness feature and does not provide guaranteed or immediate emergency notifications.
- Set `US_PULSE_INGESTION_ENABLED=false` to disable external requests in a local/test environment. Refresh intervals can be changed using `US_PULSE_WEATHER_REFRESH_MS`, `US_PULSE_NEWS_REFRESH_MS`, and `US_PULSE_INGESTION_INITIAL_DELAY_MS`.

## API

All routes require the existing bearer-token authentication. Both `ROLE_EMPLOYEE` and `ROLE_MANAGER` can access the shared feed. Bookmarks and quiz attempt history are scoped to the authenticated user; user IDs are taken from the principal.

| Method | Route | Purpose |
| --- | --- | --- |
| GET | `/api/v1/us-pulse/cities` | City configuration and current city/India times |
| GET | `/api/v1/us-pulse/feed` | Paginated feed; optional `category`, `cityId`, `bookmarked`, `page`, and `size` filters |
| POST | `/api/v1/us-pulse/bookmarks/{itemId}` | Save an item for the current user |
| DELETE | `/api/v1/us-pulse/bookmarks/{itemId}` | Remove the current user’s bookmark |
| GET | `/api/v1/us-pulse/quizzes/daily` | Stable daily question selected using the India calendar date |
| GET | `/api/v1/us-pulse/quizzes` | Paginated curated question bank; optional category |
| POST | `/api/v1/us-pulse/quizzes/{questionId}/attempts` | Submit selected option IDs and receive correctness, score, and explanation |
| GET | `/api/v1/us-pulse/quizzes/attempts` | Current user’s paginated quiz history |

Quiz answers and scores are validated/calculated by the backend. Quiz options do not reveal the correct answer before submission. Time-zone identifiers are IANA `ZoneId` values; server-side `ZonedDateTime` calculations handle daylight-saving and date changes.

## Source and freshness notes

NWS alerts are sourced only from the official alerts API, and are deactivated after a successful refresh no longer reports them. The feed query also excludes expired alerts. An unavailable source leaves previously cached data visible with a stale indicator rather than fabricating a current update. Emergency awareness cards link to the source and show the issuer, severity, affected area, issue time, expiry time, and verification time when supplied by NWS.

News ingestion uses RSS-provided article text and links. The keyword relevance filter is intentionally conservative and is not a general political-news feed. Review configured sources and relevance terms before widening coverage.
