# Testing the printed tree

The reporter's only output is the tree it prints to the console, so the tests assert on that tree, line by line,
against golden files (also called snapshots): text files with the expected tree. When a change alters the output,
a test fails and shows the difference. When the change is intended, one command rewrites the golden files and
`git diff` shows exactly what changed.

There are two layers, and a bug fix should usually get a test in both:

| Layer             | Command                  | What runs                                                                   | Speed        |
|-------------------|--------------------------|-----------------------------------------------------------------------------|--------------|
| Unit tests        | `mvn test`               | The reporter classes, fed with events built in the test                     | milliseconds |
| Integration tests | `mvn integration-test`   | Real Maven builds of sample projects with the reporter just built, per surefire version | seconds per project |

The unit tests are fast and easy to debug, but they only see the events the test assumes surefire sends. The integration
tests see what surefire really sends, which changes between versions (see issue #68 and the Compatibility section of
the [README](../README.md)).

* [Integration tests](#integration-tests)
  * [Layout](#layout)
  * [How a run works](#how-a-run-works)
  * [Why each piece is there](#why-each-piece-is-there)
  * [Golden files per surefire version](#golden-files-per-surefire-version)
  * [Surefire canary](#surefire-canary)
* [Unit tests](#unit-tests)
* [Adding a test for a bug](#adding-a-test-for-a-bug)
* [Commands](#commands)
* [Troubleshooting](#troubleshooting)

## Integration tests

### Layout

```
src/it/
├── settings.xml                  Maven settings used by every sample build
├── verify-tree.groovy            Shared check: extracts the tree from build.log and compares it
├── nested-tree/                  One sample project ("scenario") per directory
│   ├── pom.xml                   Uses the reporter with the UNICODE theme
│   ├── src/test/java/sample/     The JUnit5 tests whose tree is asserted
│   ├── src/test/resources/junit-platform.properties
│   ├── verify.groovy             One line that runs ../verify-tree.groovy
│   ├── expected-output.txt       Golden file, the expected tree from the oldest surefire version on
│   ├── expected-output-3.5.3.txt Golden file from surefire 3.5.3 on, which groups a @TestFactory without parameters
│   ├── expected-output-3.6.0.txt Golden file from 3.6.0 on, which reports the @Nested class of a @Disabled class
│   └── expected-output-3.7.0.txt Golden file from 3.7.0 on, which reports the tests inside that @Nested class
├── hide-results-on-success/      EMOJI theme, hideResultsOnSuccess and printBlankLineBetweenTests
│   └── ...
├── parameterized-grouping/       UNICODE theme and the grouping of parameterized tests
│   ├── ...
│   ├── expected-output.txt       Golden file for 3.0.0 and 3.2.5: a @RepeatedTest and a @TestFactory without parameters are not grouped
│   └── expected-output-3.5.3.txt Golden file from 3.5.3 on, where they are grouped
├── failsafe-nested-tree/         nested-tree's tests run with maven-failsafe-plugin instead of surefire
│   ├── pom.xml                   Same configuration on maven-failsafe-plugin, reads ../nested-tree/src/test
│   ├── invoker.properties        Runs mvn verify, failsafe runs in the integration-test phase
│   └── verify.groovy             Compares with nested-tree's golden files
├── failure-focus/                UNICODE theme, printTestCounts, collapseSuccessfulClasses, hideSuccessfulNestedClasses and hideResultsOnSuccess
│   └── ...                       Green, failing and skipped classes, with the failure first, in the middle and last
├── print-test-counts/            The same classes with only printTestCounts
├── parallel-tree/                nested-tree's samples and 8 more classes, run by JUnit5 in parallel
│   └── verify.groovy             Sets sortClassBlocks, the classes complete in any order
├── slow-tests/                   UNICODE theme, slowTestThreshold of 250ms, tests that sleep for 1s
│   └── ...
├── slow-tests-emoji/             slow-tests' tests with the EMOJI theme and the threshold as 0.25s
│   └── ...
├── fork-count/                   parallel-tree's tests in 8 forks, compared with parallel-tree's golden files
├── fork-stdout/                  8 classes that print 10 lines each, in 8 forks, with printStdoutOnSuccess
├── verify-summary.groovy         Shared check: the failure summary in build.log and the GitHub job summary file
├── failure-summary/              printFailureSummary and githubStepSummary, with JUnit5ConsoleOutputTreeReporter
│   ├── invoker.properties        Sets GITHUB_STEP_SUMMARY, the file the reporter appends to
│   ├── expected-summary.txt      Golden file, the "Failed tests" block
│   └── expected-github-summary.md  Golden file, what is appended to GITHUB_STEP_SUMMARY
├── failure-summary-forks/        The same tests in 3 forks, summary compared with sortSummary
├── failure-summary-failsafe/     The same tests with maven-failsafe-plugin, run twice in the same build
└── failing-build/                A failing test without testFailureIgnore: the build must fail
    ├── invoker.properties        invoker.buildResult = failure
    └── verify.groovy             Checks the results surefire counted, then the tree
```

Each scenario is a small but complete Maven project. Its tests can be read side by side with its
`expected-output.txt` without any knowledge of the reporter internals.

### How a run works

`mvn integration-test` goes through the normal lifecycle first (`compile`, `test`, `package`), so the unit tests run
and the reporter jar is built. Then the [maven-invoker-plugin](https://maven.apache.org/plugins/maven-invoker-plugin/)
takes over, in two executions configured in the root `pom.xml`:

1. **`install-for-it`** (`invoker:install`, phase `pre-integration-test`) installs the jar just built into
   `target/local-repo`, a Maven repository used only by the integration tests.
2. **`run-it`** (`invoker:run`, phase `integration-test`), for each directory in `src/it` that has a `pom.xml`:
   1. Copies the scenario to `target/it/surefire-<version>/<scenario>` and replaces the `@...@` placeholders in its
      `pom.xml` with values from the root pom: `@project.version@` becomes the reporter version just built,
      `@junit-bom.version@` the JUnit version, and so on.
   2. Runs `mvn test -Dsurefire.version=<version>` on the copy, using `target/local-repo` and `src/it/settings.xml`.
      A scenario's `invoker.properties` can change the goals, like `mvn verify` for `failsafe-nested-tree`.
      Everything Maven prints goes to `build.log` in the copy.
   3. Runs the scenario's `verify.groovy`, which runs `src/it/verify-tree.groovy`:
      1. Fails if `build.log` has a `ForkStarter IOException` warning, which is all surefire prints when the reporter
         throws inside it (it then drops the test set from the results, issue #116), or the warning
         `maven-surefire-junit5-tree-reporter could not print the tree`, which the reporter logs when it catches its own
         error.
      2. Takes the lines between `T E S T S` and `Results:` from `build.log`. That is where the tree is printed.
      3. Normalizes them: drops `Picked up ...` notices from the JVM, ANSI colors, the `[INFO] ` prefix and trailing
         spaces, and replaces every elapsed time (`- 0.021 s`, or `- 0.021` on surefire 3.0.0) with `- <time>`.
      4. Compares the result with the golden file of the running surefire version (see
         [Golden files per surefire version](#golden-files-per-surefire-version)). If they differ, the scenario fails
         with a line diff (`-` only in the golden file, `+` only in the build).
3. The build fails if any scenario failed. Each failure shows the diff in the console.

The surefire version is `-Dit.surefire.version`, `3.7.0` (`maven.surefire.version` in the root pom) by default. CI
runs the whole build once per version in `.github/workflows/maven-test-suite.yml`. A first job, `surefire-versions`,
builds the list: the older versions in `OLDER_VERSIONS` plus `maven.surefire.version` read from the root pom.

```yaml
env:
  OLDER_VERSIONS: '["3.0.0", "3.2.5", "3.5.3", "3.6.0", "3.6.1"]'
```

The `build` job then runs once per version in that list, with `fail-fast: false`, so every version finishes and the
red jobs (named `surefire 3.0.0`, ..., `surefire 3.7.0`) show exactly which versions broke.

Moving the project to a new surefire version takes two changes:

1. `maven.surefire.version` in the root `pom.xml`. The compile dependencies, the project's own surefire and the CI
   matrix follow it.
2. The Compatibility table of the README.

A scenario whose tree changes with the new version gets a golden file for it (`-Dsnapshot.update=new`, see
[Golden files per surefire version](#golden-files-per-surefire-version)). A scenario whose tree does not change needs
nothing: the golden file of the closest older version keeps applying.

If the previous version stays supported, it is added to `OLDER_VERSIONS`. The dependency graph upload runs in its own
`dependency-graph` job, so it does not depend on the matrix.

Maven Central sometimes answers `429 Too Many Requests` to the shared GitHub runners. Two things keep CI from hitting
it too often:

* **The repository of the sample builds is cached.** setup-java only caches `~/.m2`, but the sample builds download
  every surefire version, provider and JUnit into `target/local-repo`. Each job restores and saves it with
  `actions/cache`, keyed by its surefire version and the poms, without `me/fabriciorby` (the reporter under test is
  installed there by the build). The `dependency-graph` job does not use the setup-java cache: it resolves little and
  finishes first, so it would save a nearly empty `~/.m2` under the key the build jobs share. That had already happened
  under the hash of `pom.xml`, and a saved key never changes, so the `~/.m2` key also hashes the sample poms
  (`cache-dependency-path`).
* **The resolver retries longer.** Both workflows set `MAVEN_ARGS` to retry 10 times, starting at 10 s (the default is 3
  times, starting at 5 s). `MAVEN_ARGS` also reaches the sample builds, which run in their own Maven process.

CI runs `mvn integration-test` and not `mvn verify`, because the `verify` phase also runs the gpg signing used for
releases. The release workflow runs `mvn deploy`, which passes through `integration-test`, so a release runs these
tests too.

### Why each piece is there

**maven-invoker-plugin.** It is the standard way to test Maven plugins and extensions: it runs real Maven builds and
checks them with a script. A real build is needed because the tree is built from the events surefire sends from its
forked JVM, and those events changed between versions. The plugin is the only new build dependency. It brings its
own Groovy for the scripts, so the project itself does not depend on Groovy.

**`invoker:install` and `target/local-repo`.** Each sample project is built by a separate Maven process. Inside the
root build, Maven resolves the reporter from the build itself (`target/classes`), which is why the root `pom.xml` can
use the reporter in its own surefire configuration and print the tree of its unit tests with the code that was just
changed. A separate build has no such link to the root project and can only resolve the reporter from a repository.
Since the version in `pom.xml` (for example `2.0.0`) may already exist in `~/.m2` or in Maven Central with older code,
the jar just built is installed into `target/local-repo`, a repository used only by the sample builds. That way they
always run the code under test, and `~/.m2` is left untouched.

**`src/it/settings.xml`.** It points the sample builds at the regular local repository (`@localRepositoryUrl@`) as a
remote repository. Artifacts already available there are copied instead of downloaded again into
`target/local-repo`. `mergeUserSettings` keeps the user's `~/.m2/settings.xml` (mirrors, proxies) in effect. The line
`!src/it/settings.xml` in `.gitignore` is needed because `.gitignore` ignores every `settings.xml`.

**`cloneProjectsTo` per version.** The scenarios run on copies, so the build never writes into `src/it`, and runs with
different versions keep their logs side by side in `target/it/surefire-<version>`.

**`<properties><surefire.version>`.** Passes `-Dsurefire.version` to the sample builds. Their `pom.xml` declares
`<version>${surefire.version}</version>` for the surefire plugin, so the same scenario runs with any version.

**`failsafe-nested-tree`.** The README says the reporter works with maven-failsafe-plugin, and this scenario is what
checks it. Failsafe is released together with surefire under the same version, so it uses `${surefire.version}` too
and runs with every version in the CI matrix. It reuses nested-tree's tests through `testSourceDirectory` instead of
copying them, and its `verify.groovy` sets `goldenScenario` so the tree is compared with nested-tree's golden files: the
reporter must print the same tree under both plugins. Surefire is skipped in this scenario, otherwise it would run the
same tests first and its output would be the one compared.

**`failure-focus`.** The options that cut the tree down to what failed, all on at once. The connectors (`├─`, `└─`,
`│`) have to be worked out on what is printed and not on the whole tree, so the classes put the failure where it breaks
them: first and last in its class, in the middle of green nested classes, deep in a nested class whose sibling is
hidden, and a skipped test in a nested class. `AllGreenTest` and `SkippedTest` have no failure, so they collapse into
one line. `print-test-counts` runs the same classes with just `printTestCounts`, which is also the full tree the
other scenario is cut from.

**`parallel-tree`.** JUnit5 runs its classes in parallel (`junit-platform.properties`), so surefire reports a class
while others are still running, and the classes complete in a different order on each run. Its `verify.groovy` sets
`sortClassBlocks`: the trees of the top-level classes, each starting with `┬─ ` or `── ` (UNICODE theme), are sorted
before the comparison, so the order does not matter but every line of every class does. `Par1Test` to `Par8Test` sleep
for a random time on purpose, so the classes overlap. Run without the fix for issue #82, it fails on every run.

**`fork-count`.** With `forkCount` above 1 surefire clones the reporter into the class loader of the forks, which is
where issue #82 failed before any test ran, and reports each fork from its own thread, which mixed the trees of classes
completing at the same time (issue #83). It runs parallel-tree's tests in 8 forks, one class at a time in each fork
(nested-tree's `junit-platform.properties`), and compares them with parallel-tree's golden files, with
`sortClassBlocks`. `Par1Test` to `Par8Test` wait for each other in `@AfterAll` (`Barrier`: each class leaves a file in `target/barrier` and
waits for the others, and fails the class if they do not arrive in 20 s), so the 8 forks complete their classes at the
same time, which is when the trees get mixed. Run without the fix for issue #83, it fails on most runs (9 of 10 when measured). Since it reads the tests of
other scenarios, running it alone takes them too: `-Dinvoker.test=fork-count,nested-tree,parallel-tree` (the same goes
for `failsafe-nested-tree` and nested-tree).

**`fork-stdout`.** Same idea as `fork-count`, for the output of the tests. `printStdoutOnSuccess` makes the reporter print
what each test wrote to stdout, and that goes straight to `System.out` (`ActualTreePrinter.printStdOut`), not through
the logger the tree lines use. 8 classes print 10 lines each and wait for each other in `@AfterAll`, so the 8 forks
report at the same time. Its golden file is compared with `sortClassBlocks`, so every class must print its tree line,
its test, `Standard out` and its 10 lines as one block. Run without the fix for issue #83, it fails on every run.

**`slow-tests` and `slow-tests-emoji`.** `slowTestThreshold` marks the tests that took at least the threshold (`[SLOW]`,
`🐢` in the EMOJI theme) before the elapsed time. The threshold is 250ms, and the slow tests sleep for 1s while the others
do nothing, so there are 750ms of margin on one side and 250ms on the other for a loaded CI machine. The marker has to
show up on passed and failed tests, in a `@Nested` class, and never on a skipped test. `slow-tests-emoji` reads the
tests of `slow-tests` (the same way `failsafe-nested-tree` does, so running it alone takes it too:
`-Dinvoker.test=slow-tests,slow-tests-emoji`), with the EMOJI theme and the threshold written as `0.25s`.

**`failure-summary`, `failure-summary-forks` and `failure-summary-failsafe`.** The failure summary and the GitHub job
summary are written when surefire closes the execution, which happens after the `Results:` line, where
`verify-tree.groovy` stops reading. Surefire has no end-of-execution call for the reporter of the tree, but it closes the
`consoleOutputReporter` then (once per fork), so these scenarios use `JUnit5ConsoleOutputTreeReporter` there. Their
`verify.groovy` runs `verify-tree.groovy` as usual and then `src/it/verify-summary.groovy`, which compares:
the `Failed tests (N):` block of `build.log`, which must come after `Tests run:`, with `expected-summary.txt`; and
the file the reporter appended to (`github-step-summary.md` in the copy of the scenario, set with
`invoker.environmentVariables.GITHUB_STEP_SUMMARY` in `invoker.properties`) with `expected-github-summary.md`, with the
times replaced like in the tree. Both are checked to be written once per execution, not once per fork:
`failure-summary-forks` runs 3 forks, which makes surefire close the reporter 3 times, and its classes complete in
any order, so `sortSummary` compares the failed tests, the classes with failures and the classes without in name order.
`failure-summary-failsafe` runs the tests with `maven-failsafe-plugin` in two executions of the same build (`executions`
is 2, the second one has another `reportsDirectory` because failsafe skips an execution with the same configuration),
and shares the golden files of `failure-summary` (`goldenScenario` for the tree, `summaryScenario` for the summary):
the second summary must be equal to the first, so nothing leaks from one execution to the next.
`maxFailuresInSummary` is 3 in `failure-summary` and `failure-summary-failsafe` to also cover `... and N more`. The scenarios that reuse
the tests of `failure-summary` take them with it, so running one alone needs
`-Dinvoker.test=failure-summary,failure-summary-forks,failure-summary-failsafe`.

**`failing-build`.** Every other scenario sets `testFailureIgnore`, so none of them would notice if a failing test no
longer failed the build. That is what happened with surefire 3.7.0 and reporter 2.2.0 (issue #116): the reporter threw
a `NoClassDefFoundError` inside surefire, which dropped the test set from the results, printed `Tests run: 0` and
ended in BUILD SUCCESS. This scenario has one failing test among three and no `testFailureIgnore`. Its
`invoker.properties` sets `invoker.buildResult = failure`, so the invoker expects the sample build to fail, and its
`verify.groovy` checks the results line (`Tests run: 3, Failures: 1, Errors: 0, Skipped: 0`) and `BUILD FAILURE`
before the tree. With the import that caused #116 put back, it fails on surefire 3.7.0. Since the reporter catches its
own errors (`ConsoleTreeReporter`), such a bug no longer passes the build, but the scenario still fails on the missing
tree and on the warning.

**`parameterized-grouping`.** The tree recognizes an invocation by the index surefire adds to the name of
its method (`add(int)[2]`). Surefire 3.0.0 and 3.2.5 only send it for methods with parameters, so the tests without
parameters of the scenario (`eRepeated` and `gFactory`) are not grouped there, and those two versions have their own
golden files. The scenario covers a method in the middle and at the end of a class and of a `@Nested` class (the
connectors), overloaded methods, a `@DisplayName` on the method, a failed and a skipped invocation, and a plain test
named `foo[1]` that must not be grouped.

**`<postBuildHookScript>verify</postBuildHookScript>`.** The invoker looks for `postbuild.groovy` by default. This makes
it run `verify.groovy`, the name most Maven projects use.

**`<scriptVariables>`.** Values the Groovy script receives: `itSourceDir` to find the golden files in `src/it` (the
script runs in the copy under `target`), `surefireVersion` to pick the golden file of that version, and
`snapshotUpdate` for `-Dsnapshot.update`.

**`<mavenOpts>-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8</mavenOpts>`.** The UNICODE and EMOJI themes print
characters outside ASCII. Without this, a machine with a non UTF-8 default (like a CI runner with the `POSIX` locale)
would print `?` instead, and the comparison would be meaningless.

**`<runOrder>alphabetical</runOrder>` in the sample poms.** Surefire runs test classes in file system order by
default, which differs between machines. Alphabetical order makes the tree the same everywhere.

**`junit-platform.properties` in each scenario.** Same reason, for JUnit: methods are ordered by name and `@Nested`
classes by class name. Without it, JUnit uses an order that is deterministic but hard to predict.

**`<testFailureIgnore>true</testFailureIgnore>` in the sample poms.** Scenarios have tests that fail on purpose, to
assert how failures and errors are printed. This keeps the sample build successful, so the invoker goes on to the
verify script. `failing-build` is the exception: it checks that the build fails.

**Groovy in the verify script.** It runs inside the invoker with no setup, and reads a log and compares text in a few
lines. Every scenario's `verify.groovy` is one line that runs the shared `verify-tree.groovy`, so the comparison
logic lives in one place.

### Golden files per surefire version

A golden file holds the tree from the version in its name on, until the next version that has a file:

* `expected-output-<version>.txt` is used from `<version>` up to, not including, the next versioned file.
* `expected-output.txt` is used below the lowest versioned file, so it holds the tree of the oldest versions. A
  scenario with only `expected-output.txt` prints the same tree with every version.

`verify-tree.groovy` takes the highest version lower than or equal to the running one. A qualifier is ignored, so
`3.7.1-SNAPSHOT` counts as 3.7.1. For `nested-tree`, which has `expected-output.txt`, `-3.5.3`, `-3.6.0` and `-3.7.0`:

| surefire                     | golden file                      |
|------------------------------|----------------------------------|
| 3.0.0 to 3.5.2               | `expected-output.txt`            |
| 3.5.3                        | `expected-output-3.5.3.txt`      |
| 3.6.0, 3.6.1                 | `expected-output-3.6.0.txt`      |
| 3.7.0, 3.7.1-SNAPSHOT, 3.8.0 | `expected-output-3.7.0.txt`      |

So a new surefire version, a release or a snapshot, is compared with the tree of the closest older version without any
new file, and a file is only added when that version really prints a different tree.

A version only gets its own file when surefire itself sends different events, not when the reporter has a bug:

* `nested-tree` and `parallel-tree`: 3.0.0 and 3.2.5 do not group a `@TestFactory` without parameters
  (`expected-output.txt`). 3.5.3 groups it but does not report the `@Nested` class of a `@Disabled` class at all
  (`-3.5.3`). 3.6.0 reports that class as one skipped line (`-3.6.0`). 3.7.0 reports the skipped test inside it, so
  the class becomes a node with the test under it (`-3.7.0`).
* `parameterized-grouping` and `hide-parameterized-runs`: 3.0.0 and 3.2.5 do not send the index of a `@RepeatedTest`
  or `@TestFactory` without parameters, so those invocations are not grouped (`expected-output.txt`, `-3.5.3`).
* `aborted-tests`: from 3.6.0 on, surefire reports the tests of the class in another order (`-3.6.0`).
* `vintage-init-error`: up to 3.5.3 the JUnit4 `initializationError` comes with the class name in front
  (`expected-output.txt`), from 3.6.0 on without it (`-3.6.0`).

Before adding a file for a version, check whether the reporter can print the same tree from what that version sends.
That is how `sample.DisabledClassTest$InnerTest` on 3.6.0, and again on 3.7.0, became `InnerTest`, like the other
versions.

`-Dsnapshot.update` has two modes, and both only write when the tree differs from the golden file in use:

* `-Dsnapshot.update=true` writes the golden file in use. This is the one for a change in the reporter: the tree changes
  for the versions that file covers.
* `-Dsnapshot.update=new` writes `expected-output-<running version>.txt`. This is the one for a new surefire version that
  prints a different tree: the file in use keeps the tree of the older versions.

### Surefire canary

The CI matrix only runs the versions this project already knows. Issue #116 showed the gap: surefire 3.7.0 removed a
class the reporter used, every failing test of the users on 3.7.0 passed the build, and CI only saw it once
Dependabot's weekly bump ran. `.github/workflows/surefire-canary.yml` runs every day (and by hand from the Actions
tab) against the versions the matrix does not have yet:

* the latest release of `maven-surefire-plugin`, `<release>` of its `maven-metadata.xml` in Maven Central;
* the latest snapshot, `<latest>` in the [Apache snapshot repository](https://repository.apache.org/content/repositories/snapshots),
  so a change on surefire's master shows up before it is released. Its job adds that repository to
  `~/.m2/settings.xml`, which the sample builds merge with `src/it/settings.xml`.

Each version runs `mvn integration-test -Dit.surefire.version=<version>` with the reporter of master, built against
`maven.surefire.version`, which is what a user moving to that surefire version gets. A version without its own golden
file is compared with the closest older one (see [Golden files per surefire version](#golden-files-per-surefire-version)),
so a new version only fails when it prints a different tree or breaks the build, like `failing-build` checks.

A download refused by Maven Central (`429`, a `5xx` or `Could not transfer artifact`, in the build or in a sample build)
is not a surefire change. When a job fails that way and no scenario failed its checks (`AssertionError`), it waits 10
minutes and runs once more. If Maven Central refuses again, the job fails on a separate step, `Maven Central
unavailable`, instead of `Integration tests`.

When a job fails, the `report` job opens an issue titled `Surefire canary failed` with the versions and a link to the
run, or comments on that issue if it is still open. When every failed job only failed on `Maven Central unavailable`, it
opens nothing and leaves a notice on the run. What to do next depends on the diff in the red job: a bug in the
reporter gets fixed, and a tree that surefire really changed gets its golden file with `-Dsnapshot.update=new`. The
issue is closed by hand once the canary is green again.

## Unit tests

The unit tests feed `ConsoleTreeReporter` with surefire's report objects directly, with no Maven and no fork. The
pieces in `src/test/java/org/apache/maven/plugin/surefire/report`:

* **`CapturingLogger`** keeps every line the reporter prints, so a test can assert on them.
* **`SurefireEmulator`** reads a test class by reflection and sends the reporter the same events maven-surefire-plugin
  3.6.0 sends: each class is started before its `@Nested` classes and completed after them, with the results
  collected since the last completed class. It returns the printed lines. Classes and methods are sorted by name,
  because Java does not specify the order reflection returns them in. Every test passes unless the unit test says otherwise with
  `withOutcome("SimpleClassName.methodName", ReportEntryType.FAILURE)` (also `ERROR` and `SKIPPED`), which reports
  that method with that result. The integration tests are still the ones that see what surefire sends for a real
  failure, a skipped test or a stack trace.
* **`Snapshot.assertMatches(name, lines)`** normalizes the lines the same way as `verify-tree.groovy` and compares them
  with `src/test/resources/snapshots/<name>.txt`.
* **`TreeSnapshotTest`** uses all of the above for the sample classes in `org.apache.maven.plugin.surefire`, every
  theme and some options.
* **`ParallelForksTest`** runs several `SurefireEmulator`s at the same time on one shared `CapturingLogger`, the way
  surefire reports the forks of `forkCount` above 1, and checks each class is printed in one piece.

When the exact events matter (an event order or a field only one surefire version sends), build them by hand like
`QualifiedSourceNameTest` does, and assert on `CapturingLogger.lines`.

These tests only use what the project already depended on: JUnit Jupiter (including `junit-jupiter-params`), AssertJ
and the surefire APIs.

## Adding a test for a bug

Every bug fix comes with a test that fails before the fix and passes after it. In the workflow below the expected tree
is written by hand first, so the golden file states what the output *should* be, not what the faulty code prints.

1. **Reproducing the bug in a scenario.** The test classes from the bug report go into the scenario whose
   configuration matches. A bug that needs a different configuration (a theme or an option) gets a new scenario,
   usually a copy of an existing one:

   ```bash
   cp -r src/it/nested-tree src/it/issue-123-short-description
   ```

   In the copy, the `artifactId` and the `statelessTestsetInfoReporter` configuration of the `pom.xml` are adjusted,
   the test classes in `src/test/java/sample` are replaced, and the copied `expected-output*.txt` files are deleted.
   The tests are kept as small as the bug allows, carry `@DisplayName`s, and do not call `Thread.sleep`, since the
   elapsed times are replaced anyway.

2. **Writing the expected tree.** The scenario's `expected-output.txt` holds the tree as it should be printed, with
   `- <time>` in place of every elapsed time. The quickest way to get there is to generate the current, wrong tree and
   then correct it by hand:

   ```bash
   mvn integration-test -Dinvoker.test=issue-123-short-description -Dsnapshot.update=true
   # then src/it/issue-123-short-description/expected-output.txt is edited into the correct tree
   ```

   For a bug in an existing scenario, its existing golden file is edited the same way.

3. **Confirming the failure.** Without `-Dsnapshot.update`, the run fails and the diff shows the bug:

   ```bash
   mvn integration-test -Dinvoker.test=issue-123-short-description
   ```

4. **Adding a unit test where possible.** When the bug also shows up through `SurefireEmulator`, the test class is added
   to `TreeSnapshotTest`. When it depends on specific events, the events are built by hand as in
   `QualifiedSourceNameTest`. The new unit test must fail as well before the fix.

5. **Fixing the code** in `src/main` until both tests pass.

6. **Checking the other surefire versions.** CI runs every version on the pull request, and the same check runs
   locally with:

   ```bash
   for v in 3.0.0 3.2.5 3.5.3 3.6.0 3.6.1 3.7.0; do mvn integration-test -Dit.surefire.version=$v; done
   ```

   When one version prints a different tree, the first question is whether the reporter can print the same tree from
   what that version sends (see [Golden files per surefire version](#golden-files-per-surefire-version)). Only when
   surefire really sends something different does that version get its own golden file, which then also covers the
   newer versions up to the next file:

   ```bash
   mvn integration-test -Dit.surefire.version=3.6.0 -Dinvoker.test=issue-123-short-description -Dsnapshot.update=new
   ```

7. **Reviewing the golden files in `git diff`** before committing. A golden file is the test's assertion, so an
   unreviewed golden file asserts nothing. The scenario, its golden files and the fix are committed together.

## Commands

| What                                              | Command                                                                       |
|---------------------------------------------------|-------------------------------------------------------------------------------|
| Unit tests only                                   | `mvn test`                                                                    |
| Unit and integration tests, surefire 3.7.0        | `mvn integration-test`                                                        |
| Integration tests with another surefire version   | `mvn integration-test -Dit.surefire.version=3.5.3`                            |
| One scenario                                      | `mvn integration-test -Dinvoker.test=nested-tree`                             |
| Skip the unit tests                               | add `-DskipTests` (the sample builds still run their own tests)               |
| Skip the integration tests                        | add `-Dinvoker.skip=true`                                                     |
| Accept an intended change in the output           | add `-Dsnapshot.update=true` to any of the above, then review `git diff`      |
| Add the tree a new surefire version prints        | add `-Dsnapshot.update=new` with `-Dit.surefire.version`, then review `git diff` |

## Troubleshooting

**Where is the output of a sample build?** In `target/it/surefire-<version>/<scenario>/build.log`. It has the whole
Maven output, including the tree and the stack traces of the tests that fail on purpose.

**A scenario fails but the diff looks the same.** The difference is usually invisible: trailing spaces are removed,
but other whitespace and characters that look alike (`─` and `-`) are not. A diff tool comparing the golden
file with the tree in `build.log` shows it.

**`?` instead of the tree characters in the console.** That is only the terminal's encoding. `build.log` and the golden
files are UTF-8, and the comparison uses those.

**`golden file missing`.** The scenario has no `expected-output.txt` yet. It is created as described in
[Adding a test for a bug](#adding-a-test-for-a-bug).

**The sample build fails before running the tests.** The cause is in `build.log`. A version that doesn't exist in Maven
Central, or a version not yet in the local repository while offline, fails during dependency resolution.

**Debugging the reporter inside a sample build.** The reporter runs in the sample build's Maven process. That build
can be started by hand from its copy, with the same local repository, and a debugger attached on port 8000:

```bash
cd target/it/surefire-3.7.0/nested-tree
mvnDebug test -Dsurefire.version=3.7.0 -Dmaven.repo.local=../../../local-repo
```
