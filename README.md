# Asset Management — UI Automation (Selenium + TestNG)

MedPlus **AssetManagement** automated tests: Page Object Model, TestNG suites, ExtentReports, JSON data providers.

## Requirements

- **JDK 17**
- **Maven 3.8+**
- **Chrome** (chromedriver resolved automatically — see below)
- JNLP / Sikuli assets as used by `JNLPLauncherPage` (path in `GlobalData.properties`)

## Configuration

| File | Purpose |
|------|---------|
| `src/main/java/resources/GlobalData.properties` | Browser, DB URL, logins, chromedriver paths, **`sikuli.images.dir`** (JNLP Sikuli PNGs) |
| `src/main/java/resources/GlobalData.local.properties` | **Optional**, gitignored — local overrides / secrets |
| `GlobalData.properties.example` | Template for new environments |

### Environment overrides

Properties can be overridden without editing files:

- Pattern: `ASSET_FW_` + key in uppercase, dots → underscores.  
- Examples: `ASSET_FW_DB_PASS`, `ASSET_FW_LOGIN_MAKER_PASSWORD`, `ASSET_FW_DB_URL`, `ASSET_FW_SIKULI_IMAGES_DIR`.

### Chromedriver resolution

1. `chromedriver.path` if set **and** file exists  
2. Else `chromedriver.fallback.path` if file exists  
3. Else **WebDriverManager** downloads a matching driver  

### Screenshots

- **Failure** and **toast** captures use Selenium `TakesScreenshot` → **viewport only** (visible browser window), not a full stitched scroll of the page.

## Run tests

```bash
# Default Surefire (picks tests per your POM / IDE)
mvn test

# Regression suite
mvn test -DsuiteXmlFile=testSuites/Regression.xml

# Smoke: one class, all positive flows (data: src/test/java/data/smoke/*.json)
mvn test -DsuiteXmlFile=testSuites/Smoke.xml
```

## Reports

- **Extent:** `reports/runs/<yyyy-MM-dd_HHmmss>/index.html`  
- **Latest run path:** `reports/ExtentLatestRun.txt`  
- **PNG screenshots:** `reports/*.png`  

## Parallel execution

`testSuites/Regression.xml` uses `parallel="false"` for stable, sequential runs. To parallelize, set e.g. `parallel="tests"` and `thread-count` on the `<suite>` per [TestNG docs](https://testng.org/doc/documentation-main.html#parallel-running) (validate on your environment first).

## Framework layout

- `abstractcomponent` — `AbstractComponent`, `FrameworkConfig`, `ExtentReportBridge`, `ScreenshotHelper`
- `pages/` — Page Objects
- `testcomponent` — `BaseTest`, `Listeners` (implements `ITestListener` + `IClassListener`)
- `tests/` — Test classes + `data/*.json`

See **STANDARDS.md** for coding conventions.

## Retry behaviour

`AbstractComponent.MAX_RETRIES` is the number of **retries after the first attempt** (e.g. `1` ⇒ at most **2** attempts total) for wrapped flaky interactions.
