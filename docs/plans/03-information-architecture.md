# Batch 3 — Information Architecture

**Goal:** add the "country" perspective as a first-class destination, the map view that MapLibre has been quietly waiting for, and a tracking-health diagnostic screen.

## Items

### 8. Country-detail screen ✅ DONE
A single page that pulls together everything the app knows about one country.

- **Route**: `country/{code}`.
- **Content**:
  - Hero: flag + country name + total days this calendar/tax year + lifetime days.
  - Visa coverage card: current visa (if any) with days remaining; "Add visa" CTA if none.
  - 183-day & Schengen relevance: shown when applicable.
  - All stays in this country (paged or scrollable list).
  - Evidence count + thumbnails.
- **Entry points**: tap any country code chip — `StayRow`, `CurrentStayCard`, `VisaRow`, `RecentStays`, map (item #9).
- **Domain**: new `domain/usecase/CountryDetailUseCase.kt` aggregating from `CountryStayRepository`, `VisaRepository`, `EvidenceRepository`. Pure for everything except the IO assembly.
- **Files**:
  - sharedLogic: `usecase/CountryDetailUseCase.kt` + test.
  - sharedUI: `ui/model/CountryDetailUiState.kt`, `ui/viewmodel/CountryDetailViewModel.kt`, `ui/screens/CountryDetailScreen.kt`.
  - androidApp: navigation wiring in `NomadTrackNavHost.kt`.
- **Open Q**: surface Batch 2's projections (#5 Schengen, #6 residency) here? Yes if they exist — this is the natural home.

### 9. Map view of stays ✅ DONE
World map shaded by days visited.

- **Tech**: MapLibre Native Android (already in stack). Country boundaries asset (`ne_50m_admin_0_countries.geojson`) is already bundled — same dataset the reverse geocoder uses.
- **MVP**: choropleth — fill each country polygon with an opacity proportional to days visited in the selected window. Tap → `CountryDetailScreen`.
- **Toggle**: time window — this year / tax year / all time.
- **Optional v2**: ping cluster markers (city-level granularity) — defer.
- **Files**:
  - androidApp: new `ui/map/MapScreen.kt` + ViewModel, MapLibre style JSON in assets.
  - sharedLogic: `usecase/CalculateDaysByCountry.kt` likely already exists (`calculateDaysInCountries`) — reuse.
  - Navigation: add `map` route + a bottom-nav entry or icon.
- **Open Q**: Compose-Multiplatform map binding vs platform-specific (Android-only for now). Lean platform-specific — iOS port comes later anyway, and the MapLibre Compose wrapper is still rough.

### 10. Tracking health screen ✅ DONE
A single screen that shows whether the system is actually working.

- **Sections**:
  - Tracking switch (existing).
  - Last ping: timestamp + country + relative ("4 h ago").
  - Battery optimization: status + "Fix this" CTA opening system settings.
  - Background location permission: status + CTA.
  - Foreground service: running yes/no.
  - Ping stats: total, last 7 d, last 24 h.
  - Pending stay (if any) — same data the Overview shows, but with the raw numbers for debugging.
- **Entry point**: Settings → "Tracking health".
- **Files**:
  - androidApp: existing `DiagnosticsViewModel.kt` is the right home — extend or restructure.
  - sharedUI: new `ui/screens/TrackingHealthScreen.kt`.
- **Open Q**: ship now (mostly read-only) or wait until manual stay correction (Batch 1) so we can add "Add manual ping" debug action? Lean ship now.

## Recommended in-batch order

1. **#10 (tracking health)** — smallest, no UI dependencies, ships value fast. Useful for the user immediately.
2. **#8 (country detail)** — foundation that several later features depend on. Moderate effort.
3. **#9 (map view)** — biggest, but highest visual impact for showing the app to others.

## Cross-cutting concerns

- Navigation: at three screens we should make sure `NomadTrackNavHost` doesn't become a tangle. Group by feature: `country/{code}`, `map`, `tracking-health`.
- Country chip → CountryDetailScreen: introduce a `CountryChip` composable used in all relevant rows once #8 lands, replacing ad-hoc code.
