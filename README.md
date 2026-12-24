# InsightCharts Android SDK

A lightweight Android charting library using native `View` + `Canvas`. Kotlin-first and callable from Java. The host app owns API calls and passes already-parsed chart data to the SDK.

## Chart types in this starter
- LINE: multi-series lines, curved segments, optional area fill, point selection and tooltip
- BAR: vertical bars
- PIE / DONUT: proportional slices and center total
- Configurable palette, legend visibility, grid, empty-state message and animation

## Gradle integration (after publishing)
```kotlin
dependencies {
    implementation("io.github.abdulbilalkhan:insightcharts:1.0.0")
}
```

## Kotlin usage
```kotlin
val chart = InsightChartView(context)
chart.setChart(
    ChartConfig(
        type = ChartType.LINE,
        palette = ChartPalette(
            seriesColors = listOf(Color.rgb(220, 0, 62), Color.rgb(255, 126, 0))
        ),
        showLegend = true,
        showTooltip = true,
        curvedLines = true,
        filledArea = true
    ),
    listOf(
        ChartSeries("Sales", listOf(
            ChartEntry("20 Dec", 0f), ChartEntry("21 Dec", 120f),
            ChartEntry("22 Dec", 240f), ChartEntry("23 Dec", 2f)
        ), Color.rgb(220, 0, 62)),
        ChartSeries("Transactions", listOf(
            ChartEntry("20 Dec", 0f), ChartEntry("21 Dec", 180f),
            ChartEntry("22 Dec", 310f), ChartEntry("23 Dec", 90f)
        ), Color.rgb(255, 126, 0))
    )
)
container.addView(chart)
```

## Java usage
```java
InsightChartView chart = new InsightChartView(context);
ChartConfig config = new ChartConfig(
    ChartType.DONUT, new ChartPalette(), true, true, true,
    true, false, false, "No data available", true
);
List<ChartEntry> slices = Arrays.asList(
    new ChartEntry("UPI", 65f, Color.RED),
    new ChartEntry("Card", 25f, Color.BLUE),
    new ChartEntry("Cash", 10f, Color.GRAY)
);
chart.setChart(config, Collections.singletonList(
    new ChartSeries("Payment modes", slices, Color.RED)
));
container.addView(chart);
```

## Security boundary
- No INTERNET permission, API client, analytics, identifiers, or credential storage.
- Pass validated, bounded numeric data from the host app. Do not pass secrets into chart labels.
- SDK does not authenticate or authorize API requests; those controls belong to the host app/backend.
- Review dependency updates, exported components, release signing, SBOM and VAPT findings before production release.

## Release checklist
1. Add unit/instrumentation tests for zero, negative, NaN/infinite, huge and empty datasets.
2. Verify accessibility descriptions, RTL, large font scaling, TalkBack and touch targets.
3. Add screenshot tests for each chart type, palette and empty state.
4. Run Android Lint, dependency vulnerability scan, secret scan and VAPT on the consuming app.
5. Publish signed AAR to Maven Central or GitHub Packages; configure credentials only in CI secrets.
6. Replace the sample coordinates / API usage with the host app's own API response mapping.

## Important status
This is a starter implementation, not a completed security certification or VAPT report. The initial renderer should undergo functional, accessibility, performance and security testing before release.
