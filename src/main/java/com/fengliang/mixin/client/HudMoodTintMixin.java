package com.fengliang.mixin.client;

import com.fengliang.RoleRuntimeFix;
import com.fengliang.RollerSkaterProvider;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.client.SREClient;
import io.wifi.starrailexpress.client.gui.HudMoodRenderer;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.utils.client.betterrender.FakeGuiGraphics;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 让本模组角色的左上角心情图标「一定出现」。
 *
 * <p>上游 {@code HudMoodRenderer.renderHud} 只有两条渲染分支：{@code MoodType.FAKE} 走
 * {@code renderKiller}、{@code REAL} 走 {@code renderCivilian}，<b>其它值（含 null）什么都不画</b>。
 * 运行时 {@code moodType} 一旦被 habitrain_core 的 overlay 重置成 null，角色就会整个心情图标消失。
 * 这里在入口兜底：本模组角色若既不是 FAKE 也不是 REAL 就写回 REAL；杀手中立（清洁工）按上游
 * 嬉命人 / 爱慕者的口径强制 FAKE + 浅粉。
 *
 * <p><b>刻意不做图标染色</b>（用户 2026-12-01 确认「与爱慕者一致」）：上游 {@code renderCivilian} /
 * {@code renderKiller} 画图标都用不带 tint 的 {@code blitSprite(sprite,x,y,w,h)}，{@code getMoodColor()}
 * 只作用于图标下方的心情条。{@code FakeGuiGraphics} 虽有一个 6 参数
 * {@code blitSprite(sprite,x,y,w,h,int)} 重载，但那个 int 是 <b>z 深度</b>（内部转调
 * {@code enqueueBlitSpriteZ}），不是颜色 —— 早前把它当 ARGB 传会把图标画到 z=0xFFFFC0CB 这一层，
 * 整块被裁掉（实机症状：心情条还在、图标消失）。该类也没有任何带 color 的 blit 重载，
 * 所以只能保持贴图原色，与嬉命人 / 爱慕者完全一致。
 */
@Mixin(HudMoodRenderer.class)
public abstract class HudMoodTintMixin {

    /**
     * 兜底 moodType：
     * <ul>
     *   <li>杀手中立（清洁工）强制 {@code FAKE} + 浅粉 —— 与上游嬉命人 {@code embalmer}、
     *       爱慕者 {@code admirer} 一致：走 {@code renderKiller} 分支，{@code isNeutrals=false}
     *       所以图标为 {@code MOOD_KILLER}，心情条颜色取 {@code getMoodColor()} 的浅粉；</li>
     *   <li>其它本模组角色若 moodType 被清成空，{@code renderHud} 会两条分支都不走、
     *       整个图标消失，这里补成 REAL。</li>
     * </ul>
     */
    @Inject(method = "renderHud", at = @At("HEAD"))
    private static void fengliang$ensureMoodType(Player player, Font font, FakeGuiGraphics graphics,
                                                DeltaTracker deltaTracker, CallbackInfo ci) {
        SRERole role = fengliang$localRole();
        if (role == null) {
            return;
        }
        // 用户 2026-12-02 13:44：旱冰运动员必须走「平民图像」（绿 → 黄 → <20% 红脸），
        // 不能被 overlay 重置成 FAKE / NONE，也不受 isVigilanteTeam / isNeutrals 影响。
        if (RollerSkaterProvider.ID.equals(role.identifier())) {
            if (role.getMoodType() != MoodType.REAL) {
                role.setMoodType(MoodType.REAL);
            }
            return;
        }
        MoodType type = role.getMoodType();
        if (RoleRuntimeFix.wantsNeutralMood(role.identifier())) {
            if (type != MoodType.FAKE || role.getMoodColor() != RoleRuntimeFix.NEUTRAL_MOOD_PINK) {
                RoleRuntimeFix.forceNeutralMood(role);
            }
            return;
        }
        if (type != MoodType.FAKE && type != MoodType.REAL) {
            role.setMoodType(MoodType.REAL);
        }
    }

    /**
     * 旱冰运动员的图标强制走「平民三张图」。
     *
     * <p>用户 2026-12-02 13:44：「不是恒定，而是显示，该图标会随着 san 降低有变化，
     * 套用平民图像即可，实在不行套用冰淇莉的图像」+「只在 &lt;20% 时显红脸」。
     *
     * <p>上游 {@code renderCivilian} 选 sprite 的优先级是
     * {@code isVigilanteTeam → MOOD_VIG}、{@code isNeutrals && !isNeutralForKiller → MOOD_NEU}，
     * 之后才按心情值换 MID / DEPRESSIVE。只要这两个阵营字段被 overlay 或注册期默认值带成真，
     * 图标就会变成警长蓝 / 中立黄，永远显示不出平民的绿脸。这里直接按心情值重算，
     * 绕开那两个分支，效果与冰淇莉（纯平民）逐像素一致：
     * <ul>
     *   <li>{@code < 0.2} → {@code MOOD_DEPRESSIVE}（红脸）；</li>
     *   <li>{@code < 0.55} → {@code MOOD_MID}（黄脸）；</li>
     *   <li>其余 → {@code MOOD_HAPPY}（绿脸）。</li>
     * </ul>
     * 只改图标 sprite，不碰心情条颜色与数值。
     *
     * <p>{@code require = 0}：上游改了 {@code renderCivilian} 里 {@code blitSprite} 的调用
     * （换重载、换绘制入口）时，本注入最多失效（冰淇莉心情图标退回原版），不会把客户端拉崩。
     */
    @Redirect(method = "renderCivilian",
            at = @At(value = "INVOKE",
                    target = "Lio/wifi/utils/client/betterrender/FakeGuiGraphics;blitSprite"
                            + "(Lnet/minecraft/resources/ResourceLocation;IIII)V"),
            require = 0)
    private static void fengliang$civilianMoodIcon(FakeGuiGraphics graphics, ResourceLocation sprite,
                                                   int x, int y, int width, int height) {
        ResourceLocation actual = sprite;
        SRERole role = fengliang$localRole();
        if (role != null && RollerSkaterProvider.ID.equals(role.identifier())) {
            float mood = HudMoodRenderer.moodRender;
            if (mood < GameConstants.DEPRESSIVE_MOOD_THRESHOLD) {
                actual = HudMoodRenderer.MOOD_DEPRESSIVE;
            } else if (mood < GameConstants.MID_MOOD_THRESHOLD) {
                actual = HudMoodRenderer.MOOD_MID;
            } else {
                actual = HudMoodRenderer.MOOD_HAPPY;
            }
        }
        graphics.blitSprite(actual, x, y, width, height);
    }

    /** 本地玩家若属于本模组角色则返回其角色对象，否则 null。 */
    private static SRERole fengliang$localRole() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || SREClient.gameComponent == null) {
            return null;
        }
        SRERole role = SREClient.gameComponent.getRole(player);
        if (role == null || !RoleRuntimeFix.isFengLiangRole(role.identifier())) {
            return null;
        }
        return role;
    }
}
