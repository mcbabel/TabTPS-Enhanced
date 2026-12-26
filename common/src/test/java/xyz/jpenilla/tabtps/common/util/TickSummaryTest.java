/*
 * This file is part of TabTPS, licensed under the MIT License.
 *
 * Copyright (c) 2020-2024 Jason Penilla
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package xyz.jpenilla.tabtps.common.util;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TickSummaryTest {
  @Test
  void countsSpikesAgainstTheCurrentTarget() {
    final long[] nanos = {0, 100000000, 50000000, 50000001, 100000001, 0};
    final long[] original = nanos.clone();
    final TickSummary summary = new TickSummary(nanos, 20);
    assertEquals(4, summary.count());
    assertEquals(3, summary.overBudget());
    assertEquals(1, new TickSummary(nanos, 10).overBudget());
    assertArrayEquals(original, nanos);
  }

  @Test
  void usesNearestRankWithoutStartupZeros() {
    final long[] times = new long[120];
    Arrays.fill(times, 0, 100, 1000000);
    Arrays.fill(times, 0, 5, 80000000);
    times[0] = 120000000;
    final TickSummary summary = new TickSummary(times, 20);
    assertEquals(100, summary.count());
    assertEquals(1, summary.percentileMs(95));
    assertEquals(80, summary.percentileMs(99));
    assertEquals(120, summary.percentileMs(100));
    assertEquals(5, summary.overBudget());
  }

  @Test
  void handlesStartupAndCounterWraparound() {
    final TickTimes times = new TickTimes(100);
    final TickSummary empty = new TickSummary(times.times(), Double.NaN);
    assertEquals(0, empty.count());
    assertEquals(0, empty.overBudget());
    assertEquals(50, empty.budgetMs());
    times.add(Integer.MIN_VALUE, 13000000);
    assertEquals(13, new TickSummary(times.times(), 20).percentileMs(95));
  }
}
