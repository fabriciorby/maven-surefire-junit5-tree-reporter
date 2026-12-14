// Shared by every scenario's verify.groovy: compares the tree printed in build.log with the golden file.
//
// Variables set by the maven-invoker-plugin: basedir, itSourceDir, surefireVersion, snapshotUpdate.
// A scenario that reuses another scenario's tests sets goldenScenario to compare with that scenario's golden files.
// A scenario whose classes run in parallel sets sortClassBlocks, so the trees of its top-level classes are compared in
// name order instead of the order they completed in. Only the UNICODE theme is supported there.
//
// Golden files are picked by version range: expected-output-<version>.txt holds the tree from that surefire version on,
// until the next versioned file. expected-output.txt holds the tree below the lowest versioned file, or for every
// version when there is none. A qualifier is ignored, so 3.7.1-SNAPSHOT uses the file of 3.7.1 or the closest below.
// Run with -Dsnapshot.update=true to accept the current tree into the golden file in use, as after a change in the
// reporter, or with -Dsnapshot.update=new to write it to expected-output-<running version>.txt, when a new surefire
// version changes the tree. Either one only writes when the tree differs.

def lines = new File(basedir, 'build.log').getText('UTF-8').readLines()

// An error in the reporter inside surefire only shows up as this warning, and surefire drops the test set from the
// results (issue #116)
def forkError = lines.find { it.contains('ForkStarter IOException') }
assert !forkError: "the reporter threw an error inside surefire, see the dump file: ${forkError}"
// The reporter catches its own errors since then, and logs this warning instead
def reporterError = lines.find { it.contains('maven-surefire-junit5-tree-reporter could not print the tree') }
assert !reporterError: "the reporter failed: ${reporterError}"

def start = lines.findIndexOf { it.contains('T E S T S') }
assert start >= 0: "no surefire test output in ${basedir}/build.log"
def end = lines.findIndexOf(start) { it ==~ /\[(INFO|WARNING|ERROR)\] Results:/ }
assert end > start: "no surefire results in ${basedir}/build.log"

def actual = lines.subList(start + 2, end) // skips the dashes below T E S T S
        .findAll { !it.startsWith('Picked up ') } // JVM notice about JAVA_TOOL_OPTIONS and friends
        .collect { it.replaceAll(/\u001B\[[;\d]*m/, '') }
        .collect { it.replaceFirst(/^\[(INFO|WARNING|ERROR)\] ?/, '') }
        .collect { it.replaceFirst(/ - [\d.,]+( (s|ms|min))?$/, ' - <time>') }
        .collect { it.replaceFirst(/\s+$/, '') }
        .join('\n').trim() + '\n'
if (binding.hasVariable('sortClassBlocks') && sortClassBlocks) actual = sortedByClass(actual)

def scenarioDir = new File(itSourceDir, binding.hasVariable('goldenScenario') ? goldenScenario : basedir.name)
def golden = goldenFor(scenarioDir, surefireVersion)

if (snapshotUpdate in ['true', 'new']) {
    def current = golden.exists() ? golden.getText('UTF-8').replace('\r\n', '\n') : null
    if (current != actual) {
        // "new": the tree changed with this surefire version, so the file in use keeps the older versions
        if (snapshotUpdate == 'new') golden = new File(scenarioDir, "expected-output-${versionParts(surefireVersion).join('.')}.txt")
        golden.setText(actual, 'UTF-8')
        println "Updated ${golden}"
    }
}
assert golden.exists(): "golden file missing, run with -Dsnapshot.update=true to create ${golden}"

def expected = golden.getText('UTF-8').replace('\r\n', '\n')
if (binding.hasVariable('sortClassBlocks') && sortClassBlocks) expected = sortedByClass(expected)
if (actual != expected) {
    throw new AssertionError("Tree printed with surefire ${surefireVersion} differs from ${golden}, " +
            "run with -Dsnapshot.update=true (or =new for a tree that changed with this surefire version) to accept it\n" + diff(expected.readLines(), actual.readLines()))
}

// Splits the tree in the blocks of its top-level classes, each starting with "┬─ " or "── ", and sorts them
static String sortedByClass(String tree) {
    def blocks = []
    tree.readLines().each { line ->
        if (line ==~ /^(┬─|──) .*/ || blocks.isEmpty()) blocks << []
        blocks.last() << line
    }
    blocks.collect { it.join('\n') }.sort().join('\n') + '\n'
}

// Line diff based on the longest common subsequence, "-" is only in the golden file and "+" only in the build
static String diff(List<String> expected, List<String> actual) {
    int[][] lcs = new int[expected.size() + 1][actual.size() + 1]
    for (int i = expected.size() - 1; i >= 0; i--) {
        for (int j = actual.size() - 1; j >= 0; j--) {
            lcs[i][j] = expected[i] == actual[j] ? lcs[i + 1][j + 1] + 1 : Math.max(lcs[i + 1][j], lcs[i][j + 1])
        }
    }
    def out = []
    int i = 0, j = 0
    while (i < expected.size() || j < actual.size()) {
        if (i < expected.size() && j < actual.size() && expected[i] == actual[j]) {
            out << "  ${expected[i++]}"; j++
        } else if (j < actual.size() && (i == expected.size() || lcs[i][j + 1] >= lcs[i + 1][j])) {
            out << "+ ${actual[j++]}"
        } else {
            out << "- ${expected[i++]}"
        }
    }
    out.join('\n')
}

// The golden file of the highest version lower than or equal to the running one, or expected-output.txt
static File goldenFor(File scenarioDir, String surefireVersion) {
    def running = versionParts(surefireVersion)
    def candidates = (scenarioDir.listFiles() ?: [] as File[])
            .findAll { it.name ==~ /expected-output-\d+(\.\d+)*\.txt/ }
            .findAll { compareVersions(versionParts(it.name), running) <= 0 }
    candidates ? candidates.max { a, b -> compareVersions(versionParts(a.name), versionParts(b.name)) }
            : new File(scenarioDir, 'expected-output.txt')
}

// "3.7.1-SNAPSHOT" and "expected-output-3.7.1.txt" are both [3, 7, 1]
static List<Integer> versionParts(String text) {
    def match = text =~ /(\d+(?:\.\d+)*)/
    assert match.find(): "no version in ${text}"
    match.group(1).split(/\./).collect { it as int }
}

static int compareVersions(List<Integer> a, List<Integer> b) {
    for (int i = 0; i < Math.max(a.size(), b.size()); i++) {
        int x = i < a.size() ? a[i] : 0
        int y = i < b.size() ? b[i] : 0
        if (x != y) return x <=> y
    }
    0
}
