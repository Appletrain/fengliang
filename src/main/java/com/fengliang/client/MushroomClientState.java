package com.fengliang.client;

/**
 * 养菇人的客户端临时状态。
 *
 * <p>目前有两类数据，全部由服务端权威下发：
 * <ol>
 *   <li><b>幻觉时长</b>（见手青 8 秒 / 孢子菇 5 秒）：本地按 tick 递减，期间
 *       {@code mixin/client/MoodHallucinationMixin} 让
 *       {@code SREPlayerMoodComponent.isLowerThanMid()} 直接返回 true，
 *       复刻上游低 san 的皮肤闪烁与物品闪烁；</li>
 *   <li><b>两项种植计数</b>（孢子 / 孢子菇）：右下角 HUD 显示 {@code x/3}。
 *       计数必须在服务端算——客户端的实体追踪范围只覆盖附近，
 *       看不见自己种在别处的蘑菇。</li>
 * </ol>
 */
public final class MushroomClientState {

    private static int hallucinationTicks;
    private static int sporePlants;
    private static int bombPlants;

    private MushroomClientState() {
    }

    public static void accept(int ticks) {
        hallucinationTicks = Math.max(hallucinationTicks, ticks);
    }

    public static void acceptCounts(int spores, int bombs) {
        sporePlants = Math.max(0, spores);
        bombPlants = Math.max(0, bombs);
    }

    public static void tick() {
        if (hallucinationTicks > 0) {
            hallucinationTicks--;
        }
    }

    public static boolean isHallucinating() {
        return hallucinationTicks > 0;
    }

    public static int sporePlants() {
        return sporePlants;
    }

    public static int bombPlants() {
        return bombPlants;
    }

    public static void reset() {
        hallucinationTicks = 0;
        sporePlants = 0;
        bombPlants = 0;
    }
}
