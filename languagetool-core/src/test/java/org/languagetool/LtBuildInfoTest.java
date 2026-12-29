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

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class LtBuildInfoTest {

  @Test
  public void testBuildInfoBeforeJLanguageTool() {
    assertEquals(LtBuildInfo.OS.getVersion(), JLanguageTool.VERSION);
    assertEquals(LtBuildInfo.OS.getBuildDate(), JLanguageTool.BUILD_DATE);
    assertEquals(LtBuildInfo.OS.getShortGitId(), JLanguageTool.GIT_SHORT_ID);
  }

  @Test
  public void testFormatBuildTime() {
    assertEquals("2026-12-29 05:26:52 +0000", LtBuildInfo.formatBuildTime("2026-12-29T05:26:52+0000"));
    assertEquals("2026-02-02 08:01:22 +0100", LtBuildInfo.formatBuildTime("2026-02-02T08:01:22+0100"));
    assertNull(LtBuildInfo.formatBuildTime("26.04.2021 @ 22:25:13 CEST"));
    assertNull(LtBuildInfo.formatBuildTime(""));
    assertNull(LtBuildInfo.formatBuildTime(null));
  }

}
