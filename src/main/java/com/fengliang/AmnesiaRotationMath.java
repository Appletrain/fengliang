package com.fengliang;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 健忘症任务轮换的纯数学权重重算工具（零 Minecraft 运行时依赖，可直接进行单元测试）。
 */
public final class AmnesiaRotationMath {

    private AmnesiaRotationMath() {
    }

    /**
     * 在保持原权重总和不变的前提下排除 {@code forbidden}，仅当存在其他可选任务时生效。
     *
     * @return 是否实际移除了 {@code forbidden}
     */
    public static <K> boolean excludeAndReweight(List<Map.Entry<K, Float>> entries, K forbidden) {
        if (entries == null || forbidden == null || entries.size() <= 1) {
            return false;
        }
        float total = 0.0F;
        float remaining = 0.0F;
        boolean foundForbidden = false;
        int otherCount = 0;
        for (Map.Entry<K, Float> entry : entries) {
            float weight = entry.getValue() == null ? 0.0F : Math.max(0.0F, entry.getValue());
            total += weight;
            if (forbidden.equals(entry.getKey())) {
                foundForbidden = true;
            } else {
                remaining += weight;
                otherCount++;
            }
        }
        if (!foundForbidden || otherCount == 0 || remaining <= 0.0F) {
            return false;
        }
        float scale = total / remaining;
        List<Map.Entry<K, Float>> reweighted = new ArrayList<>(otherCount);
        for (Map.Entry<K, Float> entry : entries) {
            if (forbidden.equals(entry.getKey())) {
                continue;
            }
            float weight = entry.getValue() == null ? 0.0F : Math.max(0.0F, entry.getValue());
            reweighted.add(Map.entry(entry.getKey(), weight * scale));
        }
        entries.clear();
        entries.addAll(reweighted);
        return true;
    }

    /**
     * 洗牌后给末尾项追加极小浮点容差，防止浮点累加误差导致权重循环落空返回 null。
     */
    public static <K> void padLastEntry(List<Map.Entry<K, Float>> entries) {
        if (entries == null || entries.isEmpty()) {
            return;
        }
        int lastIdx = entries.size() - 1;
        Map.Entry<K, Float> last = entries.get(lastIdx);
        float weight = last.getValue() == null ? 0.0F : last.getValue();
        float padded = weight + Math.max(1.0E-3F, Math.abs(weight) * 1.0E-4F);
        entries.set(lastIdx, Map.entry(last.getKey(), padded));
    }
}
