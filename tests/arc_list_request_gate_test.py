"""Standalone regression test for the generated list-request queue; requires JDK 21."""
import ast
from pathlib import Path
import subprocess
import tempfile
import unittest


WORKFLOW = Path(".github/workflows/dublaj-denetim.yml")


def source(text, name):
    matches = [line.strip() for line in text.splitlines()
               if line.strip().startswith("create(shelf.with_name(" + repr(name) + "),")]
    assert len(matches) == 1, name
    call = ast.parse(matches[0]).body[0].value
    return ast.literal_eval(call.args[1])


HARNESS = r"""
import com.nuvio.tv.ui.lists.ArcListRequestGate;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

class GateTest {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) throws Exception {
        ArcListRequestGate<String> gate = new ArcListRequestGate<>();
        check(gate.offer("phone/profile1"));
        check(!gate.finish("unrelated"));
        check(!gate.finish("phone/profile1"));
        check(gate.offer("phone/profile1"));
        // A save or button press arrives while the network round trip is in progress.
        check(!gate.offer("phone/profile1"));
        check(!gate.offer("phone/profile1"));
        // The first attempt can fail and overwrite the UI status. The queue is independent.
        check(gate.finish("phone/profile1"));
        check(gate.offer("phone/profile1"));
        check(!gate.finish("phone/profile1"));
        check(gate.offer("owner/profile1"));
        check(gate.offer("owner/profile2"));
        check(gate.offer("other/profile1"));
        check(!gate.offer("owner/profile1"));
        check(!gate.finish("owner/profile2"));
        check(!gate.finish("other/profile1"));
        check(gate.finish("owner/profile1"));
        // Simultaneous requests for the same account/profile coalesce to one in-flight job.
        var pool = Executors.newFixedThreadPool(8);
        try {
            var winners = new AtomicInteger();
            var jobs = new java.util.ArrayList<Future<?>>();
            for (int i=0; i<64; i++) jobs.add(pool.submit(() -> {
                if (gate.offer("parallel")) winners.incrementAndGet();
            }));
            for (var job: jobs) job.get();
            check(winners.get() == 1);
            check(gate.finish("parallel"));
            check(gate.offer("parallel"));
            check(!gate.finish("parallel"));
        } finally { pool.shutdownNow(); }
        System.out.println("queue scenarios passed");
    }
}
"""


class GateTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.text = WORKFLOW.read_text(encoding="utf-8")

    def test_real_generated_java(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            gate = root / "ArcListRequestGate.java"
            gate.write_text(source(self.text, "ArcListRequestGate.java"), encoding="utf-8")
            test = root / "GateTest.java"
            test.write_text(HARNESS, encoding="utf-8")
            subprocess.run(["java", "-m", "jdk.compiler/com.sun.tools.javac.Main",
                            "-d", temp, str(gate), str(test)], check=True)
            subprocess.run(["java", "-cp", temp, "GateTest"], check=True)

    def test_retry_is_independent_of_status(self):
        sync = source(self.text, "ArcShelfSync.kt")
        self.assertIn("pending.offer(key)", sync)
        self.assertIn("val queued = pending.finish(key)", sync)
        self.assertIn('queued || p.getString("status","")', sync)
        self.assertIn("if (retry && scope.isActive && active(uid,profile))", sync)
        self.assertNotIn("pending.add(key)", sync)


if __name__ == "__main__":
    unittest.main()
