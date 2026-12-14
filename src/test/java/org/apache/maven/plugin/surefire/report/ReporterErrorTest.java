package org.apache.maven.plugin.surefire.report;

import org.apache.maven.surefire.api.report.RunMode;
import org.apache.maven.surefire.api.report.SimpleReportEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * An error thrown by the reporter goes up into surefire, which then drops the test set from the results and lets a
 * build with failing tests pass (issue #116). The reporter must keep its errors to itself.
 */
class ReporterErrorTest {

    private static final String CLASS = "sample.FailingTest";

    private final Utf8RecodingDeferredFileOutputStream stdout = new Utf8RecodingDeferredFileOutputStream("stdout");
    private final Utf8RecodingDeferredFileOutputStream stderr = new Utf8RecodingDeferredFileOutputStream("stderr");
    private final CapturingLogger logger = new CapturingLogger();

    @BeforeEach
    void cleanNode() {
        Node.clearTree();
    }

    @Test
    void errorWhilePrintingIsLoggedInsteadOfThrown() {
        // what surefire 3.7.0 threw with reporter 2.2.0, which used a class 3.7.0 no longer ships
        ConsoleTreeReporter reporter = new ConsoleTreeReporter(logger, ReporterOptions.builder().build()) {
            @Override
            TreePrinter getTreePrinter() {
                throw new NoClassDefFoundError("org/apache/maven/surefire/shared/utils/StringUtils");
            }
        };
        WrappedReportEntry testClass = wrap(new SimpleReportEntry(RunMode.NORMAL_RUN, 1L, CLASS, "Failing Sample",
                null, null), ReportEntryType.SUCCESS);
        TestSetStats stats = new TestSetStats(false, true);
        stats.testFailure(wrap(new SimpleReportEntry(RunMode.NORMAL_RUN, 1L, CLASS, "Failing Sample", "fails",
                "Should fail"), ReportEntryType.FAILURE));

        reporter.testSetStarting(testClass);
        assertThatNoException().isThrownBy(() -> reporter.testSetCompleted(testClass, stats, Collections.emptyList()));

        assertThat(logger.lines).anySatisfy(line -> assertThat(line)
                .contains("could not print the tree of " + CLASS)
                .contains("NoClassDefFoundError")
                .contains("The test results are not affected"));
        assertThat(logger.lines).as("surefire's own line for the class")
                .anySatisfy(line -> assertThat(line).contains("Tests run: 1").contains("Failures: 1"));
    }

    @Test
    void errorWhileStartingIsLoggedInsteadOfThrown() {
        ConsoleTreeReporter reporter = new ConsoleTreeReporter(logger, ReporterOptions.builder().build());

        // a report without a source name makes the tree fail
        assertThatNoException().isThrownBy(() -> reporter.testSetStarting(wrap(
                new SimpleReportEntry(RunMode.NORMAL_RUN, 1L, null, null, null, null), ReportEntryType.SUCCESS)));

        assertThat(logger.lines).anySatisfy(line -> assertThat(line).contains("could not print the tree of null"));
    }

    private WrappedReportEntry wrap(SimpleReportEntry entry, ReportEntryType type) {
        return new WrappedReportEntry(entry, type, 0L, 1, stdout, stderr);
    }
}
