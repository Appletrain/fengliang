package com.fengliang;

import com.fengliang.client.MushroomGrowerHud;
import com.fengliang.client.NunHud;
import com.fengliang.client.PerformerHud;
import com.fengliang.client.RollerSkaterHud;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 自动化回归测试：覆盖语言键对齐、角色组件绑定、服务端纯类零客户端常量池泄漏与核心纯逻辑契约。
 */
class FengLiangRegressionTest {

    private static final List<String> ALL_ROLE_PATHS = List.of(
            "nun",
            "king",
            "ice_cream_li",
            "cotton_admin",
            "cotton_carrier",
            "silent_hunter",
            "better_dream",
            "performer",
            "coward",
            "corpse_cleaner",
            "roller_skater",
            "mushroom_grower"
    );

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("%(?:\\d+\\$)?[sd]");

    @Test
    void langFilesHaveCompleteParityAndRequiredRoleKeys() throws IOException {
        JsonObject zh = readJsonResource("/assets/fengliang/lang/zh_cn.json");
        JsonObject en = readJsonResource("/assets/fengliang/lang/en_us.json");

        Set<String> zhKeys = new LinkedHashSet<>();
        for (Map.Entry<String, JsonElement> e : zh.entrySet()) {
            zhKeys.add(e.getKey());
        }
        Set<String> enKeys = new LinkedHashSet<>();
        for (Map.Entry<String, JsonElement> e : en.entrySet()) {
            enKeys.add(e.getKey());
        }
        assertEquals(zhKeys, enKeys, "zh_cn.json 与 en_us.json 键集合必须完全一致");

        for (String key : zhKeys) {
            String zhVal = zh.get(key).getAsString();
            String enVal = en.get(key).getAsString();
            assertEquals(extractPlaceholders(zhVal), extractPlaceholders(enVal),
                    "格式化占位符不一致: " + key);
        }

        for (String rolePath : ALL_ROLE_PATHS) {
            assertTrue(zh.has("announcement.star.role." + rolePath), "缺少 announcement.star.role." + rolePath);
            assertTrue(zh.has("announcement.star.goals." + rolePath), "缺少 announcement.star.goals." + rolePath);
            assertTrue(zh.has("info.screen.roleid." + rolePath), "缺少 info.screen.roleid." + rolePath);
            assertTrue(zh.has("info.screen.roleid." + rolePath + ".simple"),
                    "缺少 info.screen.roleid." + rolePath + ".simple");
        }
        assertTrue(zh.has("death_reason.fengliang.cotton_carrier"));
    }

    @Test
    void namespaceMigrationCoversSpawnConfigComponentsAndModels() throws IOException {
        JsonObject mod = readJsonResource("/fabric.mod.json");
        assertEquals("fengliang", mod.get("id").getAsString());
        var custom = mod.getAsJsonObject("custom");
        var aliases = custom.getAsJsonObject("starrailexpress:legacy_spawn_ids");
        assertEquals(ALL_ROLE_PATHS.stream().map(path -> "noellesroles:" + path).toList(),
                aliases.getAsJsonArray("roles").asList().stream().map(JsonElement::getAsString).toList());
        assertEquals(List.of("noellesroles:alcoholism", "noellesroles:amnesia", "noellesroles:yuai"),
                aliases.getAsJsonArray("modifiers").asList().stream().map(JsonElement::getAsString).toList());
        assertEquals(List.of("fengliang:performer", "fengliang:coward", "fengliang:sedative"),
                custom.getAsJsonArray("cardinal-components").asList().stream().map(JsonElement::getAsString).toList());
        var model = readJsonResource("/assets/fengliang/models/item/ice_cream.json");
        assertEquals("fengliang:item/ice_cream", model.getAsJsonObject("textures").get("layer0").getAsString());
        assertNotNull(getClass().getResource("/assets/fengliang/textures/item/ice_cream.png"));
        assertNotNull(getClass().getResource("/assets/fengliang/models/item/cotton_lead.json"));
    }

    @Test
    void nestedWindChargesPreserveOuterGuardAndNeverDealLethalDamage() {
        assertFalse(WindChargeExplosionFlag.isActive());
        WindChargeExplosionFlag.push();
        try {
            WindChargeExplosionFlag.push();
            try {
                assertEquals(9f, WindChargeExplosionFlag.limitDamage(10f, 12f));
                assertEquals(0f, WindChargeExplosionFlag.limitDamage(0.5f, 1f));
                assertEquals(3f, WindChargeExplosionFlag.limitDamage(10f, 3f));
            } finally {
                WindChargeExplosionFlag.pop();
            }
            assertTrue(WindChargeExplosionFlag.isActive());
        } finally {
            WindChargeExplosionFlag.pop();
        }
        assertFalse(WindChargeExplosionFlag.isActive());
    }

    @Test
    void rolesSelectEngineHooksThroughComponents() throws IOException {
        var manifest = readJsonResource("/fabric.mod.json");
        assertFalse(manifest.has("mixins"));
        var entrypoints = manifest.getAsJsonObject("entrypoints");
        assertEquals(java.util.Set.of("sre:role_bootstrap", "sre:role_client_bootstrap"),
                entrypoints.keySet().stream().filter(key -> key.contains("role"))
                        .collect(java.util.stream.Collectors.toSet()));
        assertEquals(1, entrypoints.getAsJsonArray("sre:role_bootstrap").size());
        assertEquals(1, entrypoints.getAsJsonArray("sre:role_client_bootstrap").size());
        assertNull(getClass().getResource("/fengliang.mixins.json"));
        assertNull(getClass().getResource("/fengliang.replayvoicechat.mixins.json"));

        var audit = readJsonResource("/data/fengliang/sre_roles/performer.json")
                .getAsJsonObject("components").getAsJsonObject("starrailexpress:interaction_audit");
        assertTrue(audit.get("capture_accepted_item_use").getAsBoolean());
        assertTrue(audit.get("ignore_fake_players").getAsBoolean());
        assertEquals("fengliang:performer_record", audit.get("on_accepted_use_handler").getAsString());

        var cooldown = readJsonResource("/data/fengliang/sre_roles/coward.json")
                .getAsJsonObject("components").getAsJsonObject("starrailexpress:cooldown_rule")
                .getAsJsonArray("modifiers").get(0).getAsJsonObject();
        assertEquals("fengliang:all_guns", cooldown.get("item_tag").getAsString());
        assertEquals(0.5, cooldown.get("multiplier").getAsDouble());
    }

    @Test
    void serverAndCommonClassesDoNotReferenceClientOnlyPackages() throws IOException {
        Path classesRoot = Path.of("build/classes/java/main");
        assertTrue(Files.isDirectory(classesRoot), "未找到主类输出目录: " + classesRoot.toAbsolutePath());

        List<String> leaks = new ArrayList<>();
        try (var stream = Files.walk(classesRoot)) {
            for (Path classFile : stream.filter(p -> p.toString().endsWith(".class")).toList()) {
                String rel = classesRoot.relativize(classFile).toString().replace('\\', '/');
                if (rel.startsWith("com/fengliang/client/")) {
                    continue;
                }
                for (String utf : readClassUtf8Constants(classFile)) {
                    if (utf.contains("net/minecraft/client/")
                            || utf.contains("com/fengliang/client/")) {
                        leaks.add(rel + " -> " + utf);
                    }
                }
            }
        }
        assertTrue(leaks.isEmpty(), "服务端/公共类存在客户端类泄漏（会导致专用服崩溃）: " + leaks);
    }

    @Test
    void verifyCooldownHealthEngineAndHudMath() throws IOException {
        var items = readJsonResource("/data/fengliang/tags/item/all_guns.json")
                .getAsJsonArray("values").asList().stream().filter(JsonElement::isJsonPrimitive)
                .map(JsonElement::getAsString).toList();
        assertTrue(items.containsAll(List.of("#starrailexpress:guns", "#starrailexpress:cooldown_guns",
                "noellesroles:short_shotgun", "noellesroles:trapper_net_gun", "trainmurdermystery:sniper_rifle")));
        assertEquals(0.5F, CowardConstants.SEDATIVE_GUN_COOLDOWN_FACTOR);

        // 2. 棉花管理员栓绳非致死钳制（最低 1.0 HP，且不因临时抬升回血）
        assertEquals(1.0F, CottonAdminProvider.clampNonLethalHealth(1.0F, 1.8F, true), 1.0E-5F);
        assertEquals(1.0F, CottonAdminProvider.clampNonLethalHealth(1.5F, 0.5F, false), 1.0E-5F);
        assertEquals(9.0F, CottonAdminProvider.clampNonLethalHealth(10.0F, 9.0F, false), 1.0E-5F);

        // 3. King 帝王引擎活跃期与缓慢清除判定
        assertTrue(KingProvider.isEngineStillActive(2, false, 40L, 200L));
        assertTrue(KingProvider.isEngineStillActive(0, true, 180L, 200L));
        assertFalse(KingProvider.isEngineStillActive(0, true, 200L, 200L));
        assertTrue(KingProvider.shouldRemoveEngineSlow(2, 40, 2, 40L));
        assertFalse(KingProvider.shouldRemoveEngineSlow(0, 120, 2, 40L));
        assertTrue(KingProvider.isDuplicateDeathTick(100L, 102L));
        assertFalse(KingProvider.isDuplicateDeathTick(100L, 103L));

        // 4. 旱冰运动员同 tick 推力跳过与右下角 HUD 抬升
        assertTrue(RollerSkaterProvider.shouldSkipSameTickPush(50, 50));
        assertFalse(RollerSkaterProvider.shouldSkipSameTickPush(51, 50));
        int expectedMargin = 54;
        assertEquals(expectedMargin, NunHud.BASE_BOTTOM_MARGIN);
        assertEquals(expectedMargin, PerformerHud.BOTTOM_MARGIN);
        assertEquals(expectedMargin, MushroomGrowerHud.BOTTOM_MARGIN);
        assertEquals(expectedMargin, RollerSkaterHud.BOTTOM_MARGIN);
        assertTrue(NunHud.computeBottomMargin(1, 0) > expectedMargin);
    }

    @Test
    void mushroomPoisonChanceAndOldTable() {
        // 2026-12-13 用户口径：首判 15%，附近有尸体 +10 → 25%；旧表 35:30:30 归一，毒蘑菇不再进旧表。
        assertEquals(15, MushroomConstants.poisonChancePercent(false));
        assertEquals(25, MushroomConstants.poisonChancePercent(true));
        assertEquals(95, MushroomConstants.OLD_TABLE_TOTAL);

        assertEquals(MushroomConstants.HarvestKind.BLUE_BOLETE, MushroomConstants.secondTableRoll(0));
        assertEquals(MushroomConstants.HarvestKind.BLUE_BOLETE, MushroomConstants.secondTableRoll(34));
        assertEquals(MushroomConstants.HarvestKind.UNKNOWN_MUSHROOM, MushroomConstants.secondTableRoll(35));
        assertEquals(MushroomConstants.HarvestKind.UNKNOWN_MUSHROOM, MushroomConstants.secondTableRoll(64));
        assertEquals(MushroomConstants.HarvestKind.SPORE_BOMB, MushroomConstants.secondTableRoll(65));
        assertEquals(MushroomConstants.HarvestKind.SPORE_BOMB, MushroomConstants.secondTableRoll(94));
        assertThrows(IllegalArgumentException.class, () -> MushroomConstants.secondTableRoll(95));

        // 孢子首购 100，25% 折扣后 75。
        assertEquals(75, MushroomConstants.PRICE_SPORE
                * (100 - MushroomConstants.SPORE_DISCOUNT_PERCENT) / 100);
    }

    @Test
    void cleanerFundingCoversKillerTeamAndMagician() throws IOException {
        // 2026-12-15 用户口径：杀手阵营（含迷失杀手）与魔术师都拿 15 金币并收到同款动作栏提示。
        assertTrue(CleanerProvider.receivesCleanerFundingFlags(true, false));
        assertTrue(CleanerProvider.receivesCleanerFundingFlags(false, true));
        assertTrue(CleanerProvider.receivesCleanerFundingFlags(true, true));
        assertFalse(CleanerProvider.receivesCleanerFundingFlags(false, false));
        assertEquals("你收到了来自清洁工的资助",
                readJsonResource("/assets/fengliang/lang/zh_cn.json")
                        .get("message.fengliang.cleaner.funded").getAsString());
        assertTrue(readJsonResource("/assets/fengliang/lang/en_us.json")
                .has("message.fengliang.cleaner.funded"));
    }

    @Test
    void yuaiTransferOnlyForGoodOrKillerFactions() {
        // 2026-12-13 用户口径：雨爱只在平民 / 警长 / 杀手之间转移，中立与杀手中立都不算合法目标。
        assertTrue(YuaiModifier.canHoldYuaiFlags(true, false, false, false, false));
        assertTrue(YuaiModifier.canHoldYuaiFlags(false, true, false, false, false));
        assertTrue(YuaiModifier.canHoldYuaiFlags(false, false, true, false, false));
        assertFalse(YuaiModifier.canHoldYuaiFlags(false, false, false, true, false));
        assertFalse(YuaiModifier.canHoldYuaiFlags(false, false, false, false, true));
        assertFalse(YuaiModifier.canHoldYuaiFlags(true, false, true, true, false));
    }

    @Test
    void unknownMushroomEffectPools() {
        // 2026-12-14 用户口径：13 个滤镜里排除「玩家隔离 / 时空恍惚 / 时停滤镜」，剩 10 个；语音池 16 个 + 盘丝。
        assertEquals(10, MushroomLacing.UNKNOWN_FILTER_IDS.length);
        assertEquals(16, MushroomLacing.UNKNOWN_VOICE_IDS.length);

        Set<String> filters = new LinkedHashSet<>();
        for (var id : MushroomLacing.UNKNOWN_FILTER_IDS) {
            filters.add(id.getPath());
        }
        assertEquals(10, filters.size(), "滤镜池不能有重复项");
        assertFalse(filters.contains("player_isolation"), "玩家隔离应被排除");
        assertFalse(filters.contains("time_rewind_daze"), "时空恍惚应被排除");
        assertFalse(filters.contains("time_stop_filter"), "时停滤镜应被排除");

        Set<String> voices = new LinkedHashSet<>();
        for (var id : MushroomLacing.UNKNOWN_VOICE_IDS) {
            voices.add(id.getPath());
        }
        assertEquals(16, voices.size(), "语音池不能有重复项");
        assertFalse(voices.contains("weaving"), "盘丝是原版 weaving，单独作为候选，不进 id 池");
    }

    @Test
    void cottonCarrierNamingIsConsistent() throws IOException {
        // 2026-12-21 用户口径：棉花搬运工的白色染料统一命名为「棉花」，显示文本与引用保持一致。
        JsonObject zh = readJsonResource("/assets/fengliang/lang/zh_cn.json");
        JsonObject en = readJsonResource("/assets/fengliang/lang/en_us.json");
        assertEquals("棉花", zh.get("item.fengliang.cotton").getAsString());
        assertEquals("Cotton", en.get("item.fengliang.cotton").getAsString());
        for (String key : zh.keySet()) {
            if (!key.contains("cotton_carrier")) {
                continue;
            }
            assertFalse(zh.get(key).getAsString().contains("白色染料"), "中文仍出现白色染料: " + key);
            assertFalse(en.get(key).getAsString().toLowerCase().contains("white dye"), "英文仍出现 white dye: " + key);
        }
    }

    private static JsonObject readJsonResource(String path) throws IOException {
        try (InputStream in = FengLiangRegressionTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "未找到资源文件: " + path);
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return JsonParser.parseString(text).getAsJsonObject();
        }
    }

    private static List<String> extractPlaceholders(String text) {
        List<String> list = new ArrayList<>();
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(text);
        while (matcher.find()) {
            list.add(matcher.group());
        }
        return list;
    }

    private static List<String> readClassUtf8Constants(Path classFile) throws IOException {
        List<String> strings = new ArrayList<>();
        try (DataInputStream in = new DataInputStream(Files.newInputStream(classFile))) {
            int magic = in.readInt();
            assertEquals(0xCAFEBABE, magic);
            in.readUnsignedShort(); // minor
            in.readUnsignedShort(); // major
            int cpCount = in.readUnsignedShort();
            for (int i = 1; i < cpCount; i++) {
                int tag = in.readUnsignedByte();
                switch (tag) {
                    case 1 -> strings.add(in.readUTF());
                    case 3, 4, 9, 10, 11, 12, 17, 18 -> in.skipBytes(4);
                    case 5, 6 -> {
                        in.skipBytes(8);
                        i++;
                    }
                    case 7, 8, 16, 19, 20 -> in.skipBytes(2);
                    case 15 -> in.skipBytes(3);
                    default -> throw new IOException("Unknown constant pool tag " + tag + " in " + classFile);
                }
            }
        }
        return strings;
    }
}
