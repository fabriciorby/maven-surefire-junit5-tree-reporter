# Maven Surefire JUnit5 TreeView Extension

If you are a Maven Surefire user and ever wanted a fancy tree output for your tests instead of a bunch of logs, you absolutely should try this.

This is a dependency for [maven-surefire-plugin](https://maven.apache.org/surefire/maven-surefire-plugin/), it adds a tree view for the unit tests executed using JUnit5.

[![Maven Central](https://img.shields.io/maven-central/v/me.fabriciorby/maven-surefire-junit5-tree-reporter?style=for-the-badge)](https://search.maven.org/artifact/me.fabriciorby/maven-surefire-junit5-tree-reporter)
[![Apache License, Version 2.0, January 2004](https://img.shields.io/github/license/apache/maven.svg?label=License&style=for-the-badge)](http://www.apache.org/licenses/LICENSE-2.0)
[![Build](https://img.shields.io/github/actions/workflow/status/fabriciorby/maven-surefire-junit5-tree-reporter/maven-test-suite.yml?branch=master&label=Build&style=for-the-badge)](https://github.com/fabriciorby/maven-surefire-junit5-tree-reporter/actions/workflows/maven-test-suite.yml?query=branch%3Amaster)
[![Latest surefire](https://img.shields.io/github/actions/workflow/status/fabriciorby/maven-surefire-junit5-tree-reporter/surefire-canary.yml?branch=master&label=Latest%20surefire&style=for-the-badge)](https://github.com/fabriciorby/maven-surefire-junit5-tree-reporter/actions/workflows/surefire-canary.yml)

## Installation

The Maven Repository can be found [here](https://mvnrepository.com/artifact/me.fabriciorby/maven-surefire-junit5-tree-reporter).

Configure your POM like the following

```xml
<plugin>
    <artifactId>maven-surefire-plugin</artifactId>
    <version>3.6.0</version>
    <dependencies>
        <dependency>
            <groupId>me.fabriciorby</groupId>
            <artifactId>maven-surefire-junit5-tree-reporter</artifactId>
            <version>2.2.1</version>
        </dependency>
    </dependencies>
    <configuration>
        <reportFormat>plain</reportFormat>
        <consoleOutputReporter>
            <disable>true</disable>
        </consoleOutputReporter>
        <statelessTestsetInfoReporter
                implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
        </statelessTestsetInfoReporter>
    </configuration>
</plugin>
```

### Compatibility

| `maven-surefire-plugin` | `maven-surefire-junit5-tree-reporter` |
|-------------------------|---------------------------------------|
| `3.7.0` and newer       | `2.2.1` and newer                     |
| `3.6.1`                 | `2.2.0` and newer                     |
| `3.6.0`                 | `2.0.0` and newer                     |
| `3.5.4` to `3.5.6`      | Not supported                         |
| `3.5.3` and older       | `1.5.1` or `2.0.0` and newer          |

Every supported version in the table is tested on each change. The latest `maven-surefire-plugin` release and the
latest snapshot of its next version are also tested every day, which is the **Latest surefire** badge above: when it is
red, a new surefire version changed something the reporter depends on, and an issue is opened for it.

`maven-surefire-plugin` versions `3.5.4` to `3.5.6` stopped sending the nested class of JUnit5 `@Nested` tests,
so the tree cannot be built ([apache/maven-surefire#3203](https://github.com/apache/maven-surefire/issues/3203)).
This was fixed in `3.6.0`.

Since `3.6.1`, `maven-surefire-plugin` only starts a test set for the top level class, and the `@Nested` classes
arrive inside it. The tree is built from those entries, which needs `2.2.0` or newer. With `2.1.0` and
`3.6.1` the nested classes are printed flat inside the outer class, so stay on `3.6.0` or older, or move to `2.2.0` or newer.

Since `3.7.0`, `maven-surefire-plugin` no longer ships the `StringUtils` class `2.2.0` used. With `2.2.0` and older
the tree fails to print and surefire leaves those tests out of the results, so failing tests no longer fail the build
([#116](https://github.com/fabriciorby/maven-surefire-junit5-tree-reporter/issues/116)). Use `2.2.1` or newer.

### Maven Failsafe

The extension also works with [maven-failsafe-plugin](https://maven.apache.org/surefire/maven-failsafe-plugin/), which
shares the same reporter extension API. Add the same `<dependencies>` and `<configuration>` shown above to
`maven-failsafe-plugin` too. The compatibility table above applies to `maven-failsafe-plugin` versions as well.

## Output Theme

The output can be printed using Themes:
- ASCII (default).
- UNICODE
- EMOJI

### EMOJI
```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <theme>EMOJI</theme>
</statelessTestsetInfoReporter>
```
![Imgur](https://i.imgur.com/8JuxGRO.png "EMOJI Output")

### UNICODE
```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <theme>UNICODE</theme>
</statelessTestsetInfoReporter>
```
![Imgur](https://i.imgur.com/wBSQnin.png "UNICODE Output")

### ASCII
```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <theme>ASCII</theme>
</statelessTestsetInfoReporter>
```
![Imgur](https://i.imgur.com/g6OkbqU.png "ASCII Output")

## Features

The examples use the `EMOJI` theme. Click a feature to see how to turn it on and what it prints.

<details>
<summary><b>Blank line between tests</b></summary>

```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <printBlankLineBetweenTests>true</printBlankLineBetweenTests>
</statelessTestsetInfoReporter>
```

The result prints a blank line between the trees of two classes:

```
┬─ All Green - 0.012 s
│  ├─ 🟢 Passes one - 0.004 s
│  └─ 🟢 Passes two - 0.009 s
└─ ── Green Inner - 0.021 s
      └─ 🟢 Inner passes - 0.006 s

┬─ Fail In Middle - 0.015 s
│  └─ 🟢 Top passes - 0.003 s
├─ ── Green Before - 0.011 s
│     └─ 🟢 Before passes - 0.012 s
├─ ┬─ Red Middle - 0.004 s
│  │  ├─ 🟢 Middle passes - 0.009 s
│  │  └─ 🔴 Middle fails - 0.021 s
│  ├─ ── Deep Green - 0.006 s
│  │     └─ 🟢 Deep green passes - 0.015 s
│  └─ ── Deep Red - 0.003 s
│        ├─ 🔴 Deep red errors - 0.011 s
│        └─ 🟢 Deep red passes - 0.012 s
└─ ── Green After - 0.004 s
      └─ 🟢 After passes - 0.009 s
```

</details>

<details>
<summary><b>Hide successful results (<code>hideResultsOnSuccess</code>)</b></summary>

Output in large projects could become too verbose, making failures or errors difficult to find inside the printed trees.
To reduce verbosity, the _hide successful results_ option prints only the tests that did not pass:

```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <hideResultsOnSuccess>true</hideResultsOnSuccess>
</statelessTestsetInfoReporter>
```

Without the option:

```
┬─ All Green - 0.012 s
│  ├─ 🟢 Passes one - 0.004 s
│  └─ 🟢 Passes two - 0.009 s
└─ ── Green Inner - 0.021 s
      └─ 🟢 Inner passes - 0.006 s
┬─ Fail In Middle - 0.015 s
│  └─ 🟢 Top passes - 0.003 s
├─ ── Green Before - 0.011 s
│     └─ 🟢 Before passes - 0.012 s
├─ ┬─ Red Middle - 0.004 s
│  │  ├─ 🟢 Middle passes - 0.009 s
│  │  └─ 🔴 Middle fails - 0.021 s
│  ├─ ── Deep Green - 0.006 s
│  │     └─ 🟢 Deep green passes - 0.015 s
│  └─ ── Deep Red - 0.003 s
│        ├─ 🔴 Deep red errors - 0.011 s
│        └─ 🟢 Deep red passes - 0.012 s
└─ ── Green After - 0.004 s
      └─ 🟢 After passes - 0.009 s
```

With the option:

```
┬─ All Green - 0.012 s
└─ ── Green Inner - 0.004 s
┬─ Fail In Middle - 0.009 s
├─ ── Green Before - 0.021 s
├─ ┬─ Red Middle - 0.006 s
│  │  └─ 🔴 Middle fails - 0.015 s
│  ├─ ── Deep Green - 0.003 s
│  └─ ── Deep Red - 0.011 s
│        └─ 🔴 Deep red errors - 0.012 s
└─ ── Green After - 0.004 s
```

</details>

<details>
<summary><b>Test counts (<code>printTestCounts</code>)</b></summary>

Adds the number of tests to the line of each class, including the `@Nested` ones, counting everything below it.
A failed count includes the errors, and categories with zero are left out. Default: `false`.

```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <printTestCounts>true</printTestCounts>
</statelessTestsetInfoReporter>
```

Without the option:

```
┬─ All Green - 0.012 s
│  ├─ 🟢 Passes one - 0.004 s
│  └─ 🟢 Passes two - 0.009 s
└─ ── Green Inner - 0.021 s
      └─ 🟢 Inner passes - 0.006 s
┬─ Fail In Middle - 0.015 s
│  └─ 🟢 Top passes - 0.003 s
├─ ── Green Before - 0.011 s
│     └─ 🟢 Before passes - 0.012 s
├─ ┬─ Red Middle - 0.004 s
│  │  ├─ 🟢 Middle passes - 0.009 s
│  │  └─ 🔴 Middle fails - 0.021 s
│  ├─ ── Deep Green - 0.006 s
│  │     └─ 🟢 Deep green passes - 0.015 s
│  └─ ── Deep Red - 0.003 s
│        ├─ 🔴 Deep red errors - 0.011 s
│        └─ 🟢 Deep red passes - 0.012 s
└─ ── Green After - 0.004 s
      └─ 🟢 After passes - 0.009 s
```

With the option:

```
┬─ All Green (3 passed) - 0.012 s
│  ├─ 🟢 Passes one - 0.004 s
│  └─ 🟢 Passes two - 0.009 s
└─ ── Green Inner (1 passed) - 0.021 s
      └─ 🟢 Inner passes - 0.006 s
┬─ Fail In Middle (6 passed, 2 failed) - 0.015 s
│  └─ 🟢 Top passes - 0.003 s
├─ ── Green Before (1 passed) - 0.011 s
│     └─ 🟢 Before passes - 0.012 s
├─ ┬─ Red Middle (3 passed, 2 failed) - 0.004 s
│  │  ├─ 🟢 Middle passes - 0.009 s
│  │  └─ 🔴 Middle fails - 0.021 s
│  ├─ ── Deep Green (1 passed) - 0.006 s
│  │     └─ 🟢 Deep green passes - 0.015 s
│  └─ ── Deep Red (1 passed, 1 failed) - 0.003 s
│        ├─ 🔴 Deep red errors - 0.011 s
│        └─ 🟢 Deep red passes - 0.012 s
└─ ── Green After (1 passed) - 0.004 s
      └─ 🟢 After passes - 0.009 s
```

</details>

<details>
<summary><b>Collapse successful classes (<code>collapseSuccessfulClasses</code>)</b></summary>

Prints a top-level class with no failure and no error in a single line with its counts. Classes with a failure are
printed in full. Default: `false`.

```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <collapseSuccessfulClasses>true</collapseSuccessfulClasses>
</statelessTestsetInfoReporter>
```

Without the option:

```
┬─ All Green - 0.012 s
│  ├─ 🟢 Passes one - 0.004 s
│  └─ 🟢 Passes two - 0.009 s
└─ ── Green Inner - 0.021 s
      └─ 🟢 Inner passes - 0.006 s
┬─ Fail In Middle - 0.015 s
│  └─ 🟢 Top passes - 0.003 s
├─ ── Green Before - 0.011 s
│     └─ 🟢 Before passes - 0.012 s
├─ ┬─ Red Middle - 0.004 s
│  │  ├─ 🟢 Middle passes - 0.009 s
│  │  └─ 🔴 Middle fails - 0.021 s
│  ├─ ── Deep Green - 0.006 s
│  │     └─ 🟢 Deep green passes - 0.015 s
│  └─ ── Deep Red - 0.003 s
│        ├─ 🔴 Deep red errors - 0.011 s
│        └─ 🟢 Deep red passes - 0.012 s
└─ ── Green After - 0.004 s
      └─ 🟢 After passes - 0.009 s
```

With the option:

```
── All Green (3 passed) - 0.012 s
┬─ Fail In Middle - 0.004 s
│  └─ 🟢 Top passes - 0.009 s
├─ ── Green Before - 0.021 s
│     └─ 🟢 Before passes - 0.006 s
├─ ┬─ Red Middle - 0.015 s
│  │  ├─ 🟢 Middle passes - 0.003 s
│  │  └─ 🔴 Middle fails - 0.011 s
│  ├─ ── Deep Green - 0.012 s
│  │     └─ 🟢 Deep green passes - 0.004 s
│  └─ ── Deep Red - 0.009 s
│        ├─ 🔴 Deep red errors - 0.021 s
│        └─ 🟢 Deep red passes - 0.006 s
└─ ── Green After - 0.015 s
      └─ 🟢 After passes - 0.003 s
```

`collapseSuccessfulClasses` is applied before `hideResultsOnSuccess`: a class with only passed or skipped tests becomes
one line (skipped tests do not prevent it), and its stdout and stderr are not printed, whatever the `printStdoutOnSuccess`
and `printStderrOnSuccess` options say.

</details>

<details>
<summary><b>Hide successful nested classes (<code>hideSuccessfulNestedClasses</code>)</b></summary>

Leaves out the `@Nested` classes that have no failure, error or skipped test, and keeps the path to the ones that are
left. Default: `false`.

```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <hideSuccessfulNestedClasses>true</hideSuccessfulNestedClasses>
</statelessTestsetInfoReporter>
```

Without the option:

```
┬─ All Green - 0.012 s
│  ├─ 🟢 Passes one - 0.004 s
│  └─ 🟢 Passes two - 0.009 s
└─ ── Green Inner - 0.021 s
      └─ 🟢 Inner passes - 0.006 s
┬─ Fail In Middle - 0.015 s
│  └─ 🟢 Top passes - 0.003 s
├─ ── Green Before - 0.011 s
│     └─ 🟢 Before passes - 0.012 s
├─ ┬─ Red Middle - 0.004 s
│  │  ├─ 🟢 Middle passes - 0.009 s
│  │  └─ 🔴 Middle fails - 0.021 s
│  ├─ ── Deep Green - 0.006 s
│  │     └─ 🟢 Deep green passes - 0.015 s
│  └─ ── Deep Red - 0.003 s
│        ├─ 🔴 Deep red errors - 0.011 s
│        └─ 🟢 Deep red passes - 0.012 s
└─ ── Green After - 0.004 s
      └─ 🟢 After passes - 0.009 s
```

With the option:

```
── All Green - 0.012 s
   ├─ 🟢 Passes one - 0.004 s
   └─ 🟢 Passes two - 0.009 s
┬─ Fail In Middle - 0.021 s
│  └─ 🟢 Top passes - 0.006 s
└─ ┬─ Red Middle - 0.015 s
   │  ├─ 🟢 Middle passes - 0.003 s
   │  └─ 🔴 Middle fails - 0.011 s
   └─ ── Deep Red - 0.012 s
         ├─ 🔴 Deep red errors - 0.004 s
         └─ 🟢 Deep red passes - 0.009 s
```

Use it together with `hideResultsOnSuccess` to see only what went wrong:

```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <hideSuccessfulNestedClasses>true</hideSuccessfulNestedClasses>
    <hideResultsOnSuccess>true</hideResultsOnSuccess>
</statelessTestsetInfoReporter>
```

```
── All Green - 0.012 s
┬─ Fail In Middle - 0.004 s
└─ ┬─ Red Middle - 0.009 s
   │  └─ 🔴 Middle fails - 0.021 s
   └─ ── Deep Red - 0.006 s
         └─ 🔴 Deep red errors - 0.015 s
```

</details>

<details>
<summary><b>Focus on failures: all the options together</b></summary>

```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <printTestCounts>true</printTestCounts>
    <collapseSuccessfulClasses>true</collapseSuccessfulClasses>
    <hideSuccessfulNestedClasses>true</hideSuccessfulNestedClasses>
    <hideResultsOnSuccess>true</hideResultsOnSuccess>
</statelessTestsetInfoReporter>
```

```
── All Green (3 passed) - 0.012 s
┬─ Fail In Middle (6 passed, 2 failed) - 0.004 s
└─ ┬─ Red Middle (3 passed, 2 failed) - 0.009 s
   │  └─ 🔴 Middle fails - 0.021 s
   └─ ── Deep Red (1 passed, 1 failed) - 0.006 s
         └─ 🔴 Deep red errors - 0.015 s
```

</details>

<details>
<summary><b>Slow tests (<code>slowTestThreshold</code>)</b></summary>

Tests that took at least the configured time get a marker before their elapsed time, in the warning color. The value is a number of milliseconds (`500`), or a duration like `500ms` or `2s` (`1.5s` works too). It is off by default, and an invalid value fails the build with a message saying so. Skipped tests are never marked.

```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <slowTestThreshold>250ms</slowTestThreshold>
</statelessTestsetInfoReporter>
```

Without the option:

```
┬─ Slow Sample - 2.012 s
│  ├─ 🟢 Should be instant - 0.001 s
│  ├─ 🟢 Should be slow - 1.003 s
│  ├─ 🔴 Should be slow and fail - 1.008 s
│  └─ 🟡 Should be skipped (not run, so never slow) - 0 s
```

With the option:

```
┬─ Slow Sample - 2.012 s
│  ├─ 🟢 Should be instant - 0.001 s
│  ├─ 🟢 Should be slow 🐢 - 1.003 s
│  ├─ 🔴 Should be slow and fail 🐢 - 1.008 s
│  └─ 🟡 Should be skipped (not run, so never slow) - 0 s
```

The marker is `[SLOW]` in the ASCII and UNICODE themes, and `🐢` in the EMOJI theme.

</details>

<details>
<summary><b>Failure summary (<code>printFailureSummary</code>)</b></summary>

In a big build the failures are in the middle of a long tree. The failure summary lists them all in one place, after the
totals surefire prints at the end of the run, with the same display names as the tree:

```xml
<consoleOutputReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5ConsoleOutputTreeReporter">
</consoleOutputReporter>
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <printFailureSummary>true</printFailureSummary>
    <maxFailuresInSummary>50</maxFailuresInSummary>
</statelessTestsetInfoReporter>
```

With 4 failing tests and `maxFailuresInSummary` set to `3` instead of `50` (only to show the cut), the end of the run
looks like this:

```
[ERROR] Tests run: 11, Failures: 3, Errors: 1, Skipped: 1
[INFO]
[INFO] Failed tests (4):
[INFO]   Beta, failures in the class and in a nested class > fails in the class
[INFO]   Beta, failures in the class and in a nested class > Inner > fails in the nested class
[INFO]   Gamma, an error, a failure and a skip > throws an error
[INFO]   ... and 1 more
```

- `printFailureSummary` is `false` by default. It lists the failures and the errors.
- `maxFailuresInSummary` is `50` by default. Above it the summary ends with `... and N more`.
- The summary is printed when surefire closes the execution, and surefire gives the reporter of the tree no call for
  that. It does for `consoleOutputReporter`, so `JUnit5ConsoleOutputTreeReporter` replaces
  `<consoleOutputReporter><disable>true</disable></consoleOutputReporter>`. It drops the output captured from the tests
  like `disable` does and prints the summary when the execution ends. Without it, `printFailureSummary` and
  `githubStepSummary` print and write nothing. It works with `forkCount` above 1, with `maven-failsafe-plugin` and
  with several executions in the same build.

</details>

<details>
<summary><b>GitHub job summary (<code>githubStepSummary</code>)</b></summary>

On GitHub Actions the results can also go to the page of the job. With `githubStepSummary` the reporter appends
Markdown to the file named by the environment variable `GITHUB_STEP_SUMMARY`, when the execution ends. Like the failure
summary, it needs the `JUnit5ConsoleOutputTreeReporter` shown above.

```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <githubStepSummary>true</githubStepSummary>
</statelessTestsetInfoReporter>
```

It writes one line with the totals, a collapsed `<details>` with the tree of each class with a failure, and the classes
without failures in one line:

````markdown
### Test results

11 tests: 6 passed, 4 failed, 1 skipped

<details>
<summary>Beta, failures in the class and in a nested class: 2 failed</summary>

```text
┬─ Beta, failures in the class and in a nested class - 0.041 s
│  ├─ 🔴 fails in the class - 0.012 s
│  └─ 🟢 passes - 0.001 s
└─ ── Inner - 0.026 s
      ├─ 🔴 fails in the nested class - 0.009 s
      └─ 🟢 passes in the nested class - 0 s
```

</details>

<details>
<summary>Gamma, an error, a failure and a skip: 2 failed</summary>

```text
── Gamma, an error, a failure and a skip - 0.033 s
   ├─ 🔴 throws an error - 0.010 s
   ├─ 🔴 fails - 0.008 s
   └─ 🟡 is skipped (void sample.GammaTest.skipped() is @Disabled) - 0 s
```

</details>

Classes without failures: `Alpha, all green`, `sample.DeltaTest`
````

This is how it looks on the page of the job (from the sample project in `src/it/failure-summary`, which has failing tests
on purpose):

![GitHub job summary written by githubStepSummary](docs/github-job-summary.png)

- `githubStepSummary` is `false` by default. Nothing is written when `GITHUB_STEP_SUMMARY` is not set.
- The file is only appended to, never overwritten, so every execution of the build (every module, surefire and failsafe)
  adds its own `### Test results` section.
- The trees of the classes with a failure are kept up to `maxFailuresInSummary` (the others are counted in a
  `... and N more classes with failures` line).

</details>

<details>
<summary><b>Parameterized tests</b></summary>

The invocations of a `@ParameterizedTest`, `@RepeatedTest` or `@TestFactory` are printed under a node with the name of
the method:

```
┬─ Grouping Sample - 0.2 s
│  ├─ 🟢 A plain test - 0.001 s
│  ├─ ┬─ bAdd(int, int, int) - 0.1 s
│  │  ├─ 🟢 [1] 1, 2, 3 - 0.09 s
│  │  ├─ 🔴 [2] 2, 3, 6 - 0.005 s
│  │  └─ 🟢 [3] 49, 51, 100 - 0.005 s
│  └─ ┬─ eRepeated() - 0.002 s
│     ├─ 🟢 repetition 1 of 2 - 0.001 s
│     └─ 🟢 repetition 2 of 2 - 0.001 s
```

The node shows the method as maven-surefire-plugin names it, with its signature, and the sum of the time of its
invocations. Methods with the same name and different parameters get their own node. Each invocation shows its name
without the method: `[2] 2, 3, 6` for the default name of a `@ParameterizedTest`, `repetition 1 of 2` for a
`@RepeatedTest`. A `@DisplayName` on the method is not shown on the node: surefire sends it joined to the name of
the invocation, so it is only removed from the invocation when the name has the index (`My method[2] 3` is printed as
`[2] 3`), and kept in the other cases.

An invocation is recognized by the index surefire adds to the name of its method, like `add(int, int)[2]`. maven-surefire-plugin 3.5.3 and
newer always sends it. Up to 3.2.5 it is only sent for methods with parameters, so a `@ParameterizedTest` is always
grouped, but a `@RepeatedTest` or `@TestFactory` without parameters is printed as before, one test per invocation.
With `hideResultsOnSuccess`, a method whose invocations all succeed is hidden.

With `hideSuccessfulParameterizedRuns` the successful invocations are hidden and the method stays, so only the failed
and skipped ones show. Together with `printTestCounts` the method shows how many there were. A method with only
successful invocations is printed in one line:

```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <printTestCounts>true</printTestCounts>
    <hideSuccessfulParameterizedRuns>true</hideSuccessfulParameterizedRuns>
</statelessTestsetInfoReporter>
```

```
┬─ Grouping Sample (4 passed, 1 failed) - 0.2 s
│  ├─ 🟢 A plain test - 0.001 s
│  ├─ ┬─ bAdd(int, int, int) (2 passed, 1 failed) - 0.1 s
│  │  └─ 🔴 [2] 2, 3, 6 - 0.005 s
│  └─ ── eRepeated() (2 passed) - 0.002 s
```

</details>

<details>
<summary><b>Failure details</b></summary>

By default, `<consoleOutputReporter><disable>true</disable></consoleOutputReporter>` disables all console output. To debug test failures, it may be useful to see the console output and stack traces when a test fails. To do so, you can configure this extension like this:

```xml
<statelessTestsetInfoReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5StatelessTestsetInfoTreeReporter">
    <printStacktraceOnError>true</printStacktraceOnError>
    <printStacktraceOnFailure>true</printStacktraceOnFailure>
    <printStdoutOnError>true</printStdoutOnError>
    <printStdoutOnFailure>true</printStdoutOnFailure>
    <printStdoutOnSuccess>false</printStdoutOnSuccess>
    <printStderrOnError>true</printStderrOnError>
    <printStderrOnFailure>true</printStderrOnFailure>
    <printStderrOnSuccess>false</printStderrOnSuccess>
</statelessTestsetInfoReporter>
```

</details>


## Contribute

You are welcome to contribute to the project, for this just open an issue or issue + PR to ``develop`` branch.

If you want to create your own output based on the [Theme](src/main/java/org/apache/maven/plugin/surefire/report/Theme.java) Enum, feel free to open a PR.

### Debugging

If you ever want to debug the code, please use the following command
```
mvnDebug test
```
Then attach a remote JVM debugger on port 8000

### Using SurefireEmulator

This SurefireEmulator class was developed so it's easier to debug the code.

```java
new SurefireEmulator(NestedExampleTest.class).run();
```

By running this command it's possible to debug the code almost as the actual
Surefire was running. And it also returns a List with all the lines that were
printed during the test execution.

### Testing the printed tree

The tree is compared with golden files in unit tests (`mvn test`) and in integration tests that run real Maven
builds with every supported maven-surefire-plugin version (`mvn integration-test`). Every bug fix should come with
such a test.

A daily workflow, the Surefire canary, runs the same integration tests with the latest maven-surefire-plugin release
and snapshot, and opens an issue when they fail.

[docs/integration-tests.md](docs/integration-tests.md) explains how they work, why each piece is there, and how to
add a test for a bug.
