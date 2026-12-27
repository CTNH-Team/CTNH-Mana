package com.magicbee.ctnhmana.common.multiblock.loom;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Random;

/**
 * 一轮普通抽取。只操作快照，不访问世界、仓室或 GT 总线。
 * 精魄按 I→IV 存储，元素按火水风地罪存储。灵魄数量已经过玩家单轮上限裁剪。
 * TODO 定向镌刻：另设配方类型，要求专属媒介、双倍真实成本，不使用虚元素和随机抽取。
 */
final class RuneDraw {

    static final int MAX = 2048;
    static final int VALUE = 5000;
    private static final Rune[] RUNES = Rune.values();
    private static final double[] LOG_FACTORIAL = new double[MAX + 1];

    static {
        for (int n = 2; n <= MAX; n++) LOG_FACTORIAL[n] = LOG_FACTORIAL[n - 1] + Math.log(n);
    }

    // 以下为本轮结算单。只记录最终成功镌刻的数量，未能兑现的精魄额度原样留在仓里。
    final EnumMap<Rune, Integer> outputs = new EnumMap<>(Rune.class);
    final int[] used = new int[4];
    final long[] debit = new long[5];
    // 所有纳入配比的灵魄都影响了抽取，成功开工即整批支付，不能只按最后抵扣量收费。
    final int[] catalysts;
    final double[] expected = new double[RUNES.length];
    int count;
    int ticks;

    private final long[] real;
    private final long[] virtual = new long[5];
    private final double[] weights = new double[RUNES.length];

    RuneDraw(long[] energy, int[] spirits) {
        real = energy.clone();
        catalysts = spirits.clone();
        // 冻结配比。所有同类中介仓全额相加，没有真实配给上限。
        // W = Σ (R+V)/Σ(R+V) × cost/总成本。当前等级内两个分母均为常量。
        for (int e = 0; e < 5; e++) {
            virtual[e] = (long) VALUE * spirits[e];
            for (Rune rune : RUNES) weights[rune.ordinal()] += (double) (energy[e] + virtual[e]) * rune.cost[e];
        }
    }

    // 给 UI 使用的预估与实际抽取共用初始候选池，不消耗随机数。
    void preview(int[] essence, int limit) {
        for (int tier = 4; tier > 0 && limit > 0; tier--) {
            int n = Math.min(limit, essence[tier - 1]);
            if (n == 0) continue;
            var pool = available(tier);
            // 不可生产的高阶等级不占预览额度，和实际运行时向低阶下放额度的规则保持一致。
            if (pool.isEmpty()) continue;
            double sum = weight(pool);
            for (Rune r : pool) expected[r.ordinal()] = n * weights[r.ordinal()] / sum;
            limit -= n;
        }
    }

    void run(int[] essence, int limit, Random random) {
        // 一个空无符文 + 一枚同阶精魄才可占用一个并行。高阶用不完的名额下放给低阶。
        for (int tier = 4; tier > 0 && count < limit; tier--) {
            int pending = Math.min(limit - count, essence[tier - 1]);
            if (pending == 0) continue;
            var pool = available(tier);
            while (pending > 0 && !pool.isEmpty()) {
                // 每次洗牌避免共享同一元素的符文按注册顺序争抢。先抽出计划数量，再按余额截断。
                Collections.shuffle(pool, random);
                double sum = weight(pool);
                int left = pending;
                for (int i = 0; i < pool.size() && left > 0; i++) {
                    Rune rune = pool.get(i);
                    double w = weights[rune.ordinal()];
                    // 条件二项抽样：前面类别已分配的名额不参与后续抽样，最后一类接收余量。
                    int planned = i + 1 == pool.size() ? left : binomial(left, w / sum, random);
                    left -= planned;
                    sum -= w;
                    if (planned == 0) continue;
                    int actual = capacity(rune, planned);
                    if (actual == 0) continue;
                    reserve(rune, actual);
                    pending -= actual;
                }
                // 仅重新抽取未兑现的名额。P'i = Wi / Σ剩余W；不能用扣减后的库存重算 Wi。
                // 若还有缺口，至少一种符文已耗尽某项资源，故循环最多执行本阶种类数次。
                if (pending > 0) pool.removeIf(r -> capacity(r, 1) == 0);
            }
        }
    }

    private List<Rune> available(int tier) {
        List<Rune> pool = new ArrayList<>();
        for (Rune r : RUNES) {
            if (r.tier == tier && capacity(r, 1) > 0) pool.add(r);
        }
        return pool;
    }

    private double weight(List<Rune> pool) {
        double sum = 0;
        for (Rune r : pool) sum += weights[r.ordinal()];
        return sum;
    }

    private int capacity(Rune rune, int limit) {
        // 每种必需元素均须满足两个约束：总余额足够、真实余额至少承担 10%。
        // 逐项取最小值，防止用其他元素补缺。成本表均为 10 的倍数。
        for (int e = 0; e < 5 && limit > 0; e++) {
            int cost = rune.cost[e];
            if (cost == 0) continue;
            limit = (int) Math.min(limit, Math.min((real[e] + virtual[e]) / cost, real[e] / ((cost + 9) / 10)));
        }
        return limit;
    }

    private void reserve(Rune rune, int amount) {
        for (int e = 0; e < 5; e++) {
            long cost = (long) rune.cost[e] * amount;
            long discount = Math.min(virtual[e], cost * 9 / 10);
            virtual[e] -= discount;
            real[e] -= cost - discount;
            debit[e] += cost - discount;
        }
        outputs.merge(rune, amount, Integer::sum);
        used[rune.tier - 1] += amount;
        count += amount;
        ticks = Math.max(ticks, rune.tier * 100);
    }

    /**
     * 从二项分布众数开始，按相邻概率的比值向两侧递推。避免从极小的 P(0) 开始时下溢，
     * 也无需为每个并行抛一次硬币。常见情况下只遍历众数附近几个标准差，极端时最多 n 步。
     */
    private static int binomial(int n, double p, Random random) {
        if (p <= 0) return 0;
        if (p >= 1) return n;
        int mode = (int) ((n + 1) * p);
        double mass = Math.exp(LOG_FACTORIAL[n] - LOG_FACTORIAL[mode] - LOG_FACTORIAL[n - mode] +
                mode * Math.log(p) + (n - mode) * Math.log1p(-p));
        double ticket = random.nextDouble() - mass;
        if (ticket < 0) return mode;
        double lower = mass, upper = mass;
        for (int delta = 1; delta <= n; delta++) {
            int lo = mode - delta, hi = mode + delta;
            if (lo < 0 && hi > n) break;
            if (lo >= 0) {
                lower *= (lo + 1) * (1 - p) / ((n - lo) * p);
                if ((ticket -= lower) < 0) return lo;
            }
            if (hi <= n) {
                upper *= (n - hi + 1) * p / (hi * (1 - p));
                if ((ticket -= upper) < 0) return hi;
            }
        }
        return mode; // 浮点累加的尾差归入众数。
    }
}
