package org.apache.maven.plugin.surefire.report;

import java.util.List;

import org.apache.maven.plugin.surefire.log.api.ConsoleLogger;
import org.apache.maven.surefire.api.report.TestSetReportEntry;

public class ConsoleTreeReporter extends ConsoleReporter {
    /**
     * With forkCount above 1 surefire reports each fork from its own thread, each with its own reporter, while the tree
     * is shared by all of them. The tree is only changed and printed under this lock, so each class is printed in one
     * piece.
     */
    private static final Object TREE_LOCK = new Object();

    private static final String ISSUES = "https://github.com/fabriciorby/maven-surefire-junit5-tree-reporter/issues";

    /** The stack trace of the first error is enough, the next ones would only repeat it for every class. */
    private static volatile boolean stackTraceLogged;

    private final ReporterOptions options;

    public ConsoleTreeReporter(ConsoleLogger logger, ReporterOptions options) {
        super(logger, options.isUsePhrasedClassNameInRunning(), options.isUsePhrasedClassNameInTestCaseSummary());
        this.options = options;
    }

    /*
     * An error thrown here goes up into surefire's TestSetRunListener, which then drops the test set from the results:
     * "Tests run: 0" and a successful build with failing tests (issue #116). So the errors of the tree are caught,
     * logged as a warning and the counting is left to surefire. Linkage errors are caught too, as they are what a
     * surefire version without a class the reporter uses throws.
     */

    @Override
    public void testSetStarting(TestSetReportEntry report) {
        try {
            synchronized (TREE_LOCK) {
                new TestReportHandler(report).prepare();
            }
        } catch (RuntimeException | LinkageError e) {
            warn(report, e);
        }
    }

    @Override
    public void testSetCompleted(WrappedReportEntry report, TestSetStats testSetStats, List<String> testResults) {
        try {
            synchronized (TREE_LOCK) {
                new TestReportHandler(report, testSetStats).print(getTreePrinter());
            }
        } catch (RuntimeException | LinkageError e) {
            warn(report, e);
            printDefaultSummary(report, testSetStats, testResults);
        }
    }

    /** Falls back to the lines surefire's own console reporter prints for the class. */
    private void printDefaultSummary(WrappedReportEntry report, TestSetStats testSetStats, List<String> testResults) {
        try {
            super.testSetCompleted(report, testSetStats, testResults);
        } catch (RuntimeException | LinkageError ignored) {
            // the warning was logged already, and surefire still counts the tests
        }
    }

    private void warn(TestSetReportEntry report, Throwable e) {
        ConsoleLogger logger = getConsoleLogger();
        logger.warning("maven-surefire-junit5-tree-reporter could not print the tree of " + report.getSourceName()
                + ": " + e + ". The test results are not affected. Please report it at " + ISSUES);
        if (!stackTraceLogged) {
            stackTraceLogged = true;
            logger.error(e);
        }
    }

    TreePrinter getTreePrinter() {
        return new TreePrinter(getConsoleLogger(), options);
    }
}
