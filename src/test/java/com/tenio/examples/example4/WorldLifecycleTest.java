/*
The MIT License

Copyright (c) 2016-2027 kong <congcoi123@gmail.com>

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
*/

package com.tenio.examples.example4;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tenio.engine.heartbeat.HeartBeatManagerImpl;
import com.tenio.examples.example4.constant.Example4Constant;
import com.tenio.examples.example4.world.World;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** Checks that Example4 worker resources belong only to an accepted heartbeat. */
class WorldLifecycleTest {

  /** A bounded wait for loop and worker termination. */
  private static final Duration WAIT = Duration.ofSeconds(5);

  @Test
  void rejectedStartupDoesNotStartWorkers() {
    var manager = new HeartBeatManagerImpl();
    long baseline = workers();
    var world = world();
    assertThrows(IllegalStateException.class, () -> manager.create("world", world));
    assertEquals(baseline, workers());
    manager.initialize(1);
    try {
      assertThrows(IllegalStateException.class, () -> manager.initialize(1));
      assertEquals(baseline, workers());
    } finally {
      manager.clear();
    }
  }

  @Test
  void disposalAndImmediateCancellationReleaseEveryWorker() throws InterruptedException {
    var manager = new HeartBeatManagerImpl();
    long baseline = workers();
    manager.initialize(1);
    try {
      manager.create("world", world());
      awaitWorkers(baseline + Example4Constant.NUMBER_OF_THREADS_WORKER_POOL);
      assertThrows(IllegalArgumentException.class, () -> manager.create("world", world()));
      assertEquals(baseline + Example4Constant.NUMBER_OF_THREADS_WORKER_POOL, workers());
      manager.dispose("world");
      assertTrue(manager.awaitQuiescence(WAIT));
      awaitWorkers(baseline);
      manager.create("world", world());
      manager.dispose("world");
      assertTrue(manager.awaitQuiescence(WAIT));
      awaitWorkers(baseline);
    } finally {
      manager.clear();
      assertTrue(manager.awaitQuiescence(WAIT));
      awaitWorkers(baseline);
    }
  }

  /** Creates an ordinary simulation without opening a Swing window. */
  private static World world() {
    return new World(Example4Constant.DESIGN_WIDTH, Example4Constant.DESIGN_HEIGHT);
  }

  /** Counts the actual live worker threads in this disposable test JVM. */
  private static long workers() {
    return Thread.getAllStackTraces().keySet().stream()
        .filter(thread -> thread.isAlive() && thread.getName().startsWith("worker-world-"))
        .count();
  }

  /** Waits for the exact expected worker population, not an arbitrary sleep. */
  private static void awaitWorkers(long expected) throws InterruptedException {
    long deadline = System.nanoTime() + WAIT.toNanos();
    while (workers() != expected && System.nanoTime() < deadline) {
      TimeUnit.MILLISECONDS.sleep(10);
    }
    assertEquals(expected, workers());
  }
}
