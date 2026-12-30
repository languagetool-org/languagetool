/* LanguageTool, a natural language style checker
 * Copyright (C) 2026 LanguageTool
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA  02110-1301
 * USA
 */
package org.languagetool;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

public class LtBuildInfoTest {

  @Rule
  public TemporaryFolder tempFolder = new TemporaryFolder();

  @Test
  public void testBuildInfoBeforeJLanguageTool() throws Exception {
    String gitProperties = "git.build.time=2026-12-29T05:26:52+0000\ngit.build.version=6.9-TEST\ngit.commit.id.abbrev=abc1234\n";
    try (URLClassLoader loader = isolatedLoader(gitProperties)) {
      Class<?> buildInfo = Class.forName(LtBuildInfo.class.getName(), true, loader);
      Class<?> lt = Class.forName(JLanguageTool.class.getName(), true, loader);
      assertSame(loader, buildInfo.getClassLoader());
      assertEquals("6.9-TEST", lt.getField("VERSION").get(null));
      assertEquals("2026-12-29 05:26:52 +0000", lt.getField("BUILD_DATE").get(null));
      assertEquals("abc1234", lt.getField("GIT_SHORT_ID").get(null));
    }
  }

  @Test
  public void testGitPropertiesFromAnotherLibrary() throws Exception {
    for (String buildTime : new String[] {"26.04.2021 @ 22:25:13 CEST", "\\u12"}) {
      String gitProperties = "git.build.time=" + buildTime + "\ngit.build.version=1.0\ngit.commit.id.abbrev=def5678\n";
      try (URLClassLoader loader = isolatedLoader(gitProperties)) {
        Class<?> lt = Class.forName(JLanguageTool.class.getName(), true, loader);
        assertNull(buildTime, lt.getField("VERSION").get(null));
        assertNull(buildTime, lt.getField("BUILD_DATE").get(null));
        assertNull(buildTime, lt.getField("GIT_SHORT_ID").get(null));
      }
    }
  }

  @Test
  public void testFormatBuildTime() {
    assertEquals("2026-12-29 05:26:52 +0000", LtBuildInfo.formatBuildTime("2026-12-29T05:26:52+0000"));
    assertEquals("2026-02-02 08:01:22 +0100", LtBuildInfo.formatBuildTime("2026-02-02T08:01:22+0100"));
    assertNull(LtBuildInfo.formatBuildTime("26.04.2021 @ 22:25:13 CEST"));
    assertNull(LtBuildInfo.formatBuildTime(""));
    assertNull(LtBuildInfo.formatBuildTime(null));
  }

  private URLClassLoader isolatedLoader(String gitProperties) throws IOException {
    File dir = tempFolder.newFolder();
    Files.write(new File(dir, "git.properties").toPath(), gitProperties.getBytes(StandardCharsets.ISO_8859_1));
    List<URL> urls = new ArrayList<>();
    urls.add(dir.toURI().toURL());
    for (String path : System.getProperty("java.class.path").split(File.pathSeparator)) {
      urls.add(new File(path).toURI().toURL());
    }
    return new URLClassLoader(urls.toArray(new URL[0]), ClassLoader.getPlatformClassLoader());
  }

}
