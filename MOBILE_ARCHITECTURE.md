# Mobile companion architecture

Status: production Neon schema and Mac publisher are active. The mobile PWA is
live at https://quanghpv.github.io/weird-coffee-app/. Mac and mobile Wish list
edits sync through Neon.

## Decision

Build a separate, installable mobile web app hosted as static files on GitHub Pages. Use Neon Postgres with Neon Auth and its HTTPS Data API for shared data. Keep scraping and Codex/Claude labeling on the Mac. The Mac publishes the resulting catalog and completed activity history; neither the mobile app nor the hosted database starts a refresh.

Neon is the first choice for this low-traffic personal app because its free database suspends compute when idle and resumes on request. Supabase remains a viable alternative with a mature integrated browser API and Auth, but its free projects can pause after low activity and require owner action to resume. Recheck provider limits before provisioning.

## Data flow

1. The Mac refreshes `coffee.db` and `labels.json` as it does today.
2. After the scrape and labeling stages finish, a Mac-only publisher builds a compact snapshot from the same data the desktop app displays. It sends the snapshot to Neon in one atomic update. If publication fails, the previous snapshot remains visible; a local pending state retries later.
3. The mobile app signs in, creates a member profile and personal Wish list on first use, then asks the member to choose roasters. A two-step guide points to the Browse filter sheet for later changes. It renders Browse, Wish list, completed Activity, and Feature requests. It has no refresh button, label-provider settings, or manual refresh controls.
   The Mac client's Accounts tab creates Auth users. It briefly enables production email/password signup for one browser-to-Neon request, closes signup immediately afterward, and starts a separate 90-second local watchdog before opening the window. An interrupted Mac or network outage can delay closure, so the remote signup setting must be checked after an interruption. Delete accounts through Neon Auth management, not direct SQL against its managed tables.
4. Wish list edits from either device write to Neon. Neon is authoritative for the ordered bean IDs. The Mac keeps its local ranked-bean table as a cache or migration backup, not as a second independent writer.
5. Archives are personal. The Mac mirrors the owner's local archive to Neon; members can archive on mobile. The shared snapshot contains no archive flags. The Mac publishes only coffee change events to Activity, without scan diagnostics.

## Hosted data

- `app_snapshot`: one shared version containing sanitized bean fields, labels needed by Browse, and recent coffee changes. Browser clients can read it after sign-in; only the Mac publishes it. Do not publish raw scrape text, local log lines, file paths, credentials, model prompts, or personal archive flags.
- `app_users`: one profile per signed-in account with role, Auth display name, selected roasters, setup and guide status, and revisioned Browse filters. Members choose roasters before Browse opens; the filter sheet saves subsequent changes to Neon. Only the owner has the admin role.
- `wishlist_state` and `personal_archives`: personal rows keyed by account ID. Wish list edits include the revision read by the device; conflicting edits reload the latest order. The Mac mirrors the owner's archive and reads the owner's Wish list.
- `backlog_state` stays private to the admin. Member submissions in `feature_requests` create linked admin TODOs; finishing or reopening a TODO updates the member-facing status. Both records show the poster's display name. Grants, row-level security, and authenticated functions enforce these boundaries.

## Credentials and hosting boundary

GitHub Pages serves only HTML, CSS, JavaScript, icons, and a PWA manifest over HTTPS. The site itself is public even when data access requires sign-in. The browser can contain public connection information, but never a PostgreSQL password or publisher secret. A sign-in token accompanies its Data API requests. The Mac keeps the publishing credential outside the repository, preferably in the macOS Keychain, and uses it only from local code.

The mobile app should cache its shell for installability. A later network-first cache can show the last fetched catalog while offline; Wish list edits should wait for a connection in the first version so devices do not diverge. The Mac can still scrape and label while offline and publish when connectivity returns.

## Completed build sequence

1. Create the Neon schema, owner account, grants, row-level security rules, and a revision-checked Wish list update operation. Verify signed-out and wrong-user access is denied.
2. Add a Mac publisher that prepares and validates the snapshot, publishes it atomically, records publication time/errors, and retries pending work. Backfill the existing catalog, activity, archive state, and Wish list.
3. Change the Mac Wish list endpoint to read and write the hosted authoritative list. Keep a read-only local cache for outages; show a clear sync error if edits cannot be saved.
4. Extract or share Browse, Wish list, and Activity rendering logic where practical, then build the mobile-only navigation and responsive layout without refresh controls.
5. Add the manifest, app icons, offline shell, authentication flow, and network status. Test installation and use on a phone.
6. Publish only the static mobile assets to GitHub Pages. Confirm there are no secrets or local database files in the Pages source.

## Sources checked 26 September 2026

- [GitHub Pages static hosting and public-site behavior](https://docs.github.com/en/pages/getting-started-with-github-pages/creating-a-github-pages-site)
- [Neon backend: Auth, HTTPS Data API, and current free-plan outline](https://neon.com/blog/neon-backend-is-ga)
- [Supabase free-project pausing](https://supabase.com/docs/guides/platform/free-project-pausing)
- [PWA installation requirements](https://developer.mozilla.org/en-US/docs/Web/Progressive_web_apps/Guides/Making_PWAs_installable)

## Loading and notification recovery

The mobile client coalesces startup, resume, reconnection and polling reads. Each attempt has a 12-second deadline; temporary failures retry up to three attempts with backoff. Authentication failures force a session refresh. The complete profile/catalog/Wish-list/archive bundle is validated before it replaces the previous screen, and sign-out or local edits cancel outstanding reads. A failure keeps already loaded data visible and offers Retry. Diagnostics omit tokens and credentials. Connection messages appear only for loading, failures and offline use.

After installation and account setup, a one-time Enable / Not now prompt requests notification permission from a tap. Existing grants synchronize the push subscription on load/resume; permissions changed in Android or browser settings are picked up without a permanent toggle in the app.
