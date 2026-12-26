/*
 * This file is part of TabTPS, licensed under the MIT License.
 *
 * Copyright (c) 2020-2024 Jason Penilla
 * Copyright (c) 2026 MCbabel (Forge and Fabric support)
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
package xyz.jpenilla.tabtps.launcher;

import java.io.IOException;
import java.util.Properties;

final class FmlAdapter {
  private FmlAdapter() {
  }

  static void load(final String version) {
    final Properties adapters = new Properties();
    try (final var input = FmlAdapter.class.getResourceAsStream("/META-INF/tabtps-adapters.properties")) {
      if (input == null) {
        throw new IllegalStateException("Missing TabTPS adapter list");
      }
      adapters.load(input);
      final String name = adapters.getProperty(version);
      if (name == null) {
        throw new IllegalStateException("Unsupported Minecraft version for TabTPS: " + version);
      }
      Class.forName(name).getConstructor().newInstance();
    } catch (final IOException | ReflectiveOperationException e) {
      throw new IllegalStateException("Cannot load TabTPS for Minecraft " + version, e);
    }
  }
}
