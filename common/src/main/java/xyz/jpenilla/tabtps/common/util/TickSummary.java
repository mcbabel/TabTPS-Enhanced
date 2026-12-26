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

public final class TickSummary {
  private final long[] nanos;
  private final double budget;

  public TickSummary(final long[] samples, final double targetTps) {
    this.nanos = Arrays.stream(samples).filter(time -> time > 0).sorted().toArray();
    this.budget = 1.0E9D / (Double.isFinite(targetTps) && targetTps > 0 ? targetTps : 20.0D);
  }

  public int count() {
    return this.nanos.length;
  }

  public int overBudget() {
    int index = this.nanos.length;
    while (index > 0 && this.nanos[index - 1] > this.budget) {
      index--;
    }
    return this.nanos.length - index;
  }

  public double budgetMs() {
    return this.budget / 1.0E6D;
  }

  public double percentileMs(final int percentile) {
    if (percentile < 1 || percentile > 100) {
      throw new IllegalArgumentException("Expected 1 to 100");
    }
    if (this.nanos.length == 0) {
      return 0;
    }
    final int index = (int) ((percentile * (long) this.nanos.length - 1) / 100);
    return this.nanos[index] / 1.0E6D;
  }
}
