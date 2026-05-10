# AssetManagementWorking – Code Standards

This document defines the **uniform standard** for all Page classes and Test classes. Use it when adding or updating code.

---

## 1. Page Classes (`src/main/java/pages/`)

### 1.1 Naming and Structure
- **Class name:** Use suffix `Page` (e.g. `AssetCreatePage`, `LoginPage`, `LeaseHoldAssetCreatePage`).
- **Constructor:** Exactly one: `public PageName(WebDriver driver)` with `super(driver)`. Do **not** call `PageFactory.initElements(driver, this)` again (base `AbstractComponent` already does it).
- **Extend:** All pages extend `AbstractComponent`.

### 1.2 Locators
- **Preferred:** `@FindBy` with `private WebElement fieldName` for static elements.
- **Dynamic elements:** Use a small helper that returns `By` or uses `wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath(...)))` and pass the variable part (e.g. requestId). Avoid repeated `driver.findElement(By.xpath(...))` inside methods; if needed often, add a `@FindBy` or a protected helper in `AbstractComponent`.
- **Naming:** Prefer descriptive names: `usernameField`, `formSubmitButton`, `confirmButton`.

### 1.3 Actions and Logging
- **Use base methods:** `safeClick`, `safeSendKeys`, `safeClearAndSendKeys`, `selectFromAutocomplete`, `waitForToast`, `getToastMessage`, `waitForElementToBeVisible`, `waitForElementToBeClickable`, `setJSDate`, `refreshPage`, `assertFieldValue`.
- **Logging:** Use only `logInfo(String message)` and `logError(String message, Throwable t)` from `AbstractComponent`. Do **not** use `System.out.println` or `System.err.println` in pages.
- **Waits:** Use `waitFor(Duration)` from base for short pauses; use explicit waits (e.g. `waitForElementToBeClickable`) instead of raw `Thread.sleep`.

### 1.4 Constants
- **Messages/delimiters:** Define as `private static final String CONSTANT_NAME = "value";` at the top of the class (e.g. `SUCCESS_MESSAGE`, `REQUEST_ID_DELIMITER`).

### 1.5 Assertions and Result Types
- **Assertions in pages:** Prefer minimal assertions; use `assertFieldValue` for field checks. For complex validation (e.g. toast text), either return a result or throw; let tests do `Assert.*` for business rules.
- **Result types:** Use `AbstractComponent.ApprovalResult` and `AbstractComponent.AssetDBData` consistently. Do not duplicate these types in page classes.

### 1.6 No Shadowing
- Do **not** re-declare `WebDriver driver`, `WebDriverWait wait`, or `Actions actions` in a page; they are inherited from `AbstractComponent`.

---

## 2. Test Classes (`src/test/java/tests/`)

### 2.1 Naming and Structure
- **Class name:** Suffix `Test` (e.g. `AssetCreationTestJsonTest`, `BulkAssetCreationTest`). Prefer consistent naming: e.g. `AssetCostUpdateTest` (renamed from `AssetCostUpdationTest (fix typo “Updation”).
- **Extend:** All tests extend `BaseTest`.
- **Setup:** Use `@BeforeClass(alwaysRun = true)` to call `initializeDriver()`, create all needed Page Objects and `JNLPLauncherPage(driver, screen)`, then **use** `loginAsMaker(...)` or `loginAsChecker(...)` instead of duplicating JNLP launch + URL fetch + `driver.get` + login.
- **Teardown:** Use `@AfterClass(alwaysRun = true)` to call `safeLogout(logoutPage)` (if applicable) and `driver.quit()`. Do **not** re-initialize the driver in the middle of a test (e.g. in `approveAllRequests`).

### 2.2 Test Method Naming
- **Convention:** Use a consistent style. Prefer either:
  - `test<Feature><Action>` (e.g. `testSingleAssetCreation`, `testBulkAssetCreation`), or
  - `<action><Subject>` (e.g. `createAssetTest`, `approveAndVerifyAssets`).
- Apply one style per suite and document it in the class or in this file.

### 2.3 DataProviders
- **Name:** `@DataProvider(name = "xyz")` and method name should match (e.g. `assetData` → method `assetData()`).
- **Path:** Always use project-relative paths: `System.getProperty("user.dir") + "/src/test/java/data/YourFile.json"`. No absolute paths like `/home/developer/eclipse-workspace/...`.
- **Return type:** `Object[][]` with one row per scenario; each row typically one `HashMap<String, String>` or one object array.

### 2.4 Page and Driver Usage
- **Single driver:** One `driver` per test class lifecycle. Create pages once in `@BeforeClass` and reuse (e.g. for approval flow, reuse the same `driver` and pages after logout + login as checker).
- **Logout:** Use `safeLogout(logoutPage)` from `BaseTest` instead of calling `logoutPage.logout()` in a try/catch in every test.
- **Approval flows:** For bulk approval, call the page method with the **correct parameters** (e.g. `approveAllAssetsAndGetGrossBlocks(creatorUsername)` with username, not request ID).

### 2.5 Structure and Logging
- **Arrange/Act/Assert:** Structure tests in clear blocks (optional comments: `// Arrange`, `// Act`, `// Assert`). Put assertions at the end for the scenario.
- **Logging:** Use `Listeners.logToExtent(message)` for important steps. Prefer base/page logging for low-level actions.

### 2.6 Configuration
- **JNLP / chromedriver paths:** Prefer reading from `GlobalData.properties` or `System.getProperty("user.dir")`; avoid hardcoded absolute paths (e.g. `/home/developer/Downloads/...`) in test code.

### 2.7 Smoke (`SmokeAssetManagement`)
- **Class:** `tests.SmokeAssetManagement` — **two `@Test` methods:** (1) `smoke_maker_allCreations` — single `loginAsMaker`, then all maker creations in order; (2) `smoke_checker_allApprovals` — `safeLogout` + single `loginAsChecker`, then all approvals in order.
- **Suite:** `testSuites/Smoke.xml` — run: `mvn test -DsuiteXmlFile=testSuites/Smoke.xml`.
- **Data:** Only `src/test/java/data/smoke/Smoke*.json` (first row of each file). Edit JSON for environment-specific IDs, dates, and file paths.

---

## 3. Base and Shared Code

### 3.1 AbstractComponent (`abstractcomponent` package)
- **Retry:** All interactive operations that can stale go through `retryOperation`. `MAX_RETRIES` is the count of *retries after the first attempt* (e.g. `1` ⇒ up to 2 tries total). Do not add extra retry loops in pages unless necessary.
- **DB/config:** `DB_URL`, `DB_USER`, `DB_PASS` load from `GlobalData.properties` / `GlobalData.local.properties` via `FrameworkConfig`, with env overrides (`ASSET_FW_*`). Same defaults as before if files omit keys.
- **Logging:** `logInfo` / `logError` use SLF4J (not `System.out`).

### 3.2 BaseTest
- **Paths:** `initializeDriver()` and `getJsonDataToHashMap` use `user.dir` where appropriate. Maker/checker credentials come from `GlobalData.properties` (`login.maker.*`, `login.checker.*`) with the same defaults as the old hard-coded values. Use `getMakerUsername()` where tests need the maker username (e.g. bulk approval search).
- **Chromedriver:** Resolved from `chromedriver.path`, then `chromedriver.fallback.path`, then WebDriverManager if neither file exists.

### 3.3 Listeners
- **Extent:** `Listeners` implements `ITestListener` and `IClassListener` (does **not** extend `BaseTest`). `onBeforeClass` registers `ExtentReportBridge` so `Listeners.logToExtent` works during `@BeforeClass`. Page code uses `ExtentReportBridge` directly. Reports are under `reports/runs/<timestamp>/`; see README.

---

## 4. Checklist for New or Updated Code

**Pages**
- [ ] Class name ends with `Page` (or planned rename).
- [ ] Single constructor `(WebDriver driver)` and `super(driver)` only; no extra `PageFactory.initElements`.
- [ ] Locators via `@FindBy`; dynamic locators via helper, not scattered `driver.findElement`.
- [ ] Only `logInfo`/`logError` from base; no `System.out`/`System.err`.
- [ ] Uses base methods for click, sendKeys, select, wait, toast.
- [ ] Constants for success messages and delimiters.
- [ ] No re-declaration of `driver`, `wait`, `actions`.

**Tests**
- [ ] Extends `BaseTest`; uses `loginAsMaker`/`loginAsChecker` and `safeLogout` where applicable.
- [ ] Single driver lifecycle; no re-init in the middle of a test.
- [ ] DataProvider name and method match; paths use `user.dir`.
- [ ] Correct arguments to page methods (e.g. username vs requestId for bulk approval).
- [ ] `@AfterClass` with `safeLogout` (if needed) and `driver.quit()`.

---

## 5. Current regression tests (`src/test/java/tests/`)

| Class | JSON data | Notes |
|-------|-----------|--------|
| **TangibleAssetCreation** | `AssetCreation.json` | `createAssetTest` → `approveAndVerifyAssets`; valid/invalid rows via `valid` flag. |
| **TangibleBulkAssetCreation** | `AssetBulkCreation.json` | `createBulkAssetTest` → `approveAndVerifyBulkAssets`; uses `getMakerUsername()` for checker search. |
| **TangibleAssetCostUpdate** | `AssetCostUpdate.json` | `createCostUpdateTest` → `approveAndVerifyCostUpdates`. |
| **TangibleAssetImprovement** | `AssetImprovement.json` | Retrying `@BeforeClass` setup; `createImprovementTest` → `approveAndVerifyImprovements`. |
| **LeaseholdAssetCreation** | `LeaseholdAssetCreation.json` | `createLeaseholdAssetTest` → `approveAndVerifyLeaseholdAssets`. |
| **AssetWriteOff** | `AssetWriteOff.json` | `createWriteOffTest` → `approveAndVerifyWriteOffs`. |
| **AssetSaleOrder** | `AssetSaleOrderCreation.json` | `createSaleOrderTest` → `approveAndVerifySaleOrders`. |

**Conventions:** DataProvider `name` matches provider method name; data paths use `user.dir`; explicit `pages.*` imports (no star-import). Class names omit `Test` suffix for historical suite compatibility.

## 6. Special page constructors

- **`JNLPLauncherPage(WebDriver driver, Screen screen)`** — only page that takes `Screen` for Sikuli; image directory from **`sikuli.images.dir`** in `GlobalData.properties` (see README).
