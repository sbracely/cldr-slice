package io.github.sbracely;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class CldrSlicerTest {
    private static final Path COMMON = Path.of("cldr", "cldr-common-49", "common");
    private static CldrSlicer slicer;

    @BeforeAll
    static void setUp() throws IOException {
        assumeTrue(Files.isRegularFile(COMMON.resolve("main").resolve("root.xml")),
                "CLDR 49 source data is not installed");
        slicer = new CldrSlicer(COMMON);
    }

    @Test
    void extractsLocalizedDaysAndMonths() throws IOException {
        Map<String, String> zh = slicer.slice("zh");
        assertEquals("初一", zh.get("day.1"));
        assertEquals("正月", zh.get("month.1"));
        assertFalse(zh.containsKey("month.abbreviated.1"));
        assertEquals("闰{0}", zh.get("month.leapPattern"));

        Map<String, String> hant = slicer.slice("zh_Hant");
        assertEquals("農曆", hant.get("name"));
        assertEquals("閏{0}", hant.get("month.leapPattern"));
        assertEquals("初一", hant.get("day.1"));

        assertFalse(zh.containsKey("date.pattern.UMd"));
        assertFalse(zh.containsKey("date.pattern.zodiacUMd"));
        assertFalse(zh.containsKey("date.pattern.sexagenaryDayUMd"));
        for (String key : Set.of("date.pattern.long", "date.pattern.long.numbers",
                "numbering.default", "numbering.default.digits", "date.pattern.long.digits",
                "month.leapPattern.abbreviated", "month.leapPattern.numeric")) {
            assertFalse(zh.containsKey(key), key);
        }
    }

    @Test
    void generatedBundlesPreserveSimplifiedAndTraditionalValues(@TempDir Path output) throws IOException {
        Map<String, Map<String, String>> slices = slicer.sliceAll();
        assertEquals(Set.of("root", "zh", "zh_Hant"), slices.keySet());
        assertEquals(slicer.slice("zh"), slices.get("root"));
        assertTrue(slices.get("zh").isEmpty());
        assertEquals("西元", slices.get("zh_Hant").get("era.1"));
        assertFalse(slices.get("zh_Hant").containsKey("day.11"));
        for (var entry : slices.entrySet()) {
            String suffix = entry.getKey().equals("root") ? "" : "_" + entry.getKey();
            CldrSlicer.write(output.resolve("chinese-calendar" + suffix + ".properties"), entry.getValue());
        }
        try (var loader = new URLClassLoader(new java.net.URL[]{output.toUri().toURL()}, null)) {
            var control = ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);
            for (String[] mapping : new String[][]{
                    {"zh", "zh"}, {"zh-Hans-CN", "zh"}, {"zh-Hans-HK", "zh"},
                    {"zh-Hant", "zh_Hant"}, {"zh-Hant-HK", "zh_Hant"},
                    {"zh-HK", "zh_Hant"}, {"zh-TW", "zh_Hant"}}) {
                String locale = mapping[0];
                ResourceBundle bundle = ResourceBundle.getBundle("chinese-calendar",
                        Locale.forLanguageTag(locale), loader, control);
                Map<String, String> expected = slicer.slice(mapping[1]);
                for (var entry : expected.entrySet()) {
                    assertEquals(entry.getValue(), bundle.getString(entry.getKey()),
                            locale + " " + entry.getKey());
                }
                for (String key : Set.of("date.pattern.long", "date.pattern.long.numbers",
                        "numbering.default", "numbering.default.digits", "date.pattern.long.digits")) {
                    assertFalse(bundle.containsKey(key), locale + " " + key);
                }
                assertTrue(bundle.keySet().stream().noneMatch(key -> key.startsWith("date.pattern.UMd")
                        || key.startsWith("date.pattern.zodiacUMd")
                        || key.startsWith("date.pattern.sexagenaryDayUMd")
                        || key.startsWith("month.abbreviated.")));
            }
            Locale previousDefault = Locale.getDefault();
            try {
                Locale.setDefault(Locale.forLanguageTag("zh-Hant"));
                ResourceBundle.clearCache(loader);
                for (String locale : new String[]{"zh", "zh-CN", "zh-Hans", "zh-Hans-CN", "zh-SG"}) {
                    ResourceBundle bundle = ResourceBundle.getBundle("chinese-calendar",
                            Locale.forLanguageTag(locale), loader);
                    assertEquals("农历", bundle.getString("name"), locale);
                    assertEquals("十一月", bundle.getString("month.11"), locale);
                }
                assertEquals("農曆", ResourceBundle.getBundle("chinese-calendar",
                        Locale.forLanguageTag("zh-Hant"), loader).getString("name"));
                ResourceBundle.clearCache(loader);
                assertEquals("农历", ResourceBundle.getBundle("chinese-calendar",
                        Locale.ENGLISH, loader, control).getString("name"));
            } finally {
                Locale.setDefault(previousDefault);
                ResourceBundle.clearCache(loader);
            }
        }
    }

    @Test
    void regenerationRemovesOnlyMarkedObsoleteBundles(@TempDir Path output) throws IOException {
        Path obsolete = output.resolve("chinese-calendar_en.properties");
        Path unmarked = output.resolve("chinese-calendar_custom.properties");
        Files.writeString(obsolete, Main.LEGACY_GENERATED_HEADER + "\nname=obsolete\n");
        Files.writeString(unmarked, "name=custom\n");
        assertEquals(0, Main.run(new String[]{"--cldr-dir", COMMON.toString(), "--output", output.toString()}));
        assertFalse(Files.exists(obsolete));
        assertTrue(Files.exists(unmarked));
        for (String locale : Set.of("chinese-calendar.properties", "chinese-calendar_zh.properties",
                "chinese-calendar_zh_Hant.properties")) {
            assertFalse(Files.readString(output.resolve(locale)).contains(Main.LEGACY_GENERATED_HEADER));
        }
        try (var files = Files.list(output)) {
            assertEquals(Set.of("chinese-calendar.properties", "chinese-calendar_zh.properties",
                            "chinese-calendar_zh_Hant.properties", "chinese-calendar_custom.properties", "LICENSE"),
                    files.map(file -> file.getFileName().toString()).collect(java.util.stream.Collectors.toSet()));
        }
    }
}
