// First the results surefire counted, which decide whether the build fails, then the tree as in the other scenarios.
// An error in the reporter makes surefire drop the test set from the results: "Tests run: 0" and BUILD SUCCESS with a
// failing test (issue #116).
def log = new File(basedir, 'build.log').getText('UTF-8').replaceAll(/\u001B\[[;\d]*m/, '')
assert !log.contains('ForkStarter IOException'): "the reporter threw an error inside surefire, see the dump file in ${basedir}/build.log"
assert log =~ /(?m)^\[ERROR\] Tests run: 3, Failures: 1, Errors: 0, Skipped: 0$/:
        "surefire did not count the 3 tests and the failure, see ${basedir}/build.log"
assert log.contains('BUILD FAILURE'): "the failing test did not fail the build, see ${basedir}/build.log"

new GroovyShell(binding).evaluate(new File(itSourceDir, 'verify-tree.groovy'))
