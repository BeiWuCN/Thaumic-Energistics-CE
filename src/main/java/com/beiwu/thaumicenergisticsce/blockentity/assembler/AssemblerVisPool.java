package com.beiwu.thaumicenergisticsce.blockentity.assembler;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.nbt.CompoundTag;

/** 本机存起来的 vis：一个标量供合成扣费，六根柱子读的是按元质拆开的份额。
 * 定价读池子，{@link #reconcileAspectVis()} 让两边说的是同一件事。 */
final class AssemblerVisPool {

    // The base recipe limit and per-primal capacity scale independently.
    static final int IDLE_TARGET = 300;
    static final int ASPECT_CAPACITY = 50;
    static final int AREA = 9;
    static final int EXPANDED_ASPECT_CAPACITY = 128;
    private static final String TAG_EXPANDED = "ExpandedVis";
    private static final String TAG_LOCKED = "LockedAspectVis";
    private final int[] locked;
    private boolean expanded;

    int aspectCapacity() {
        return expanded ? EXPANDED_ASPECT_CAPACITY : ASPECT_CAPACITY;
    }

    // Keep excess in the machine, inaccessible until the card is reinstalled.
    boolean setExpanded(boolean enabled) {
        if (expanded == enabled) return false;
        expanded = enabled;
        bufferedVis = 0;
        for (int i = 0; i < aspectVis.length; i++) {
            int total = aspectVis[i] + locked[i];
            aspectVis[i] = Math.min(total, aspectCapacity());
            locked[i] = total - aspectVis[i];
            bufferedVis += aspectVis[i];
        }
        return true;
    }

    /** 池子的写入名。存档标签与更新标签共用，Jade 载荷在自己的契约里写明第一个；两个名字得一致。 */
    private static final String TAG_BUFFERED_VIS = "BufferedVis";
    private static final String TAG_ASPECT_VIS = "AspectVis";

    /** 从灵气和继电器网络抽来的环境 vis，缓冲给下一次合成。 */
    private int bufferedVis;
    /** 按元质存的 vis，索引跟组装机的元质一致：它是 {@link #bufferedVis} 的拆分，
     * 不是第二份真相；定价和停滞判定读的都是池子。 */
    private final int[] aspectVis;

    AssemblerVisPool(int primalCount) {
        this.aspectVis = new int[primalCount];
        this.locked = new int[primalCount];
    }

    int bufferedVis() {
        return bufferedVis;
    }

    void setBufferedVis(int amount) {
        this.bufferedVis = Math.clamp(amount, 0, capacity());
        reconcileAspectVis();
    }

    int aspectVis(int index) {
        return index >= 0 && index < aspectVis.length ? aspectVis[index] : 0;
    }

    int[] elements() {
        return aspectVis.clone();
    }

    void applyPayment(AssemblerVisPayment.Plan plan) {
        restoreAspects(plan.remainingElements());
    }

    int visTarget(boolean crafting, int craftPrice) {
        return capacity();
    }

    private int capacity() {
        return aspectCapacity() * aspectVis.length;
    }

    /** 把整数 vis 记到某个要素名下并加进池子；进入缓冲只有这一条路。 */
    void bankVis(int amount, int primalIndex) {
        if (amount <= 0 || primalIndex < 0 || primalIndex >= aspectVis.length) {
            return;
        }
        amount = Math.min(amount, aspectCapacity() - aspectVis[primalIndex]);
        aspectVis[primalIndex] += amount;
        bufferedVis += amount;
    }

    /** Distribute idle aura only to tanks not supplied by a relay. */
    void bankVisEvenly(int amount, int excluded) {
        // Fill the lowest eligible tanks together. At most six different levels.
        while (amount > 0) {
            int lowest = aspectCapacity();
            int next = lowest;
            int count = 0;
            for (int i = 0; i < aspectVis.length; i++) {
                if ((excluded & (1 << i)) != 0) continue;
                if (aspectVis[i] < lowest) {
                    next = lowest;
                    lowest = aspectVis[i];
                    count = 1;
                } else if (aspectVis[i] == lowest) {
                    count++;
                } else {
                    next = Math.min(next, aspectVis[i]);
                }
            }
            if (lowest == aspectCapacity()) break;
            int step = Math.min(next - lowest, Math.max(1, amount / count));
            int[] candidates = new int[count];
            int found = 0;
            for (int i = 0; i < aspectVis.length; i++) {
                if ((excluded & (1 << i)) == 0 && aspectVis[i] == lowest) {
                    candidates[found++] = i;
                }
            }
            for (int i = found - 1; i > 0; i--) {
                int j = ThreadLocalRandom.current().nextInt(i + 1);
                int tmp = candidates[i];
                candidates[i] = candidates[j];
                candidates[j] = tmp;
            }
            for (int i = 0; i < found && amount > 0; i++) {
                int give = Math.min(step, amount);
                bankVis(give, candidates[i]);
                amount -= give;
            }
        }
    }

    /** 最小存量的索引，并列者随机取。 */
    private int lowestAspect() {
        int lowest = aspectVis[0];
        for (int i = 1; i < aspectVis.length; i++) {
            lowest = Math.min(lowest, aspectVis[i]);
        }
        int count = 0;
        for (int value : aspectVis) {
            if (value == lowest) count++;
        }
        int pick = ThreadLocalRandom.current().nextInt(count);
        for (int i = 0; i < aspectVis.length; i++) {
            if (aspectVis[i] == lowest && pick-- == 0) return i;
        }
        return 0;
    }

    void spreadEvenly(int amount) {
        Arrays.fill(aspectVis, 0);
        int base = amount / aspectVis.length;
        int remainder = amount % aspectVis.length;
        Arrays.fill(aspectVis, base);
        if (remainder > 0) {
            int[] order = new int[aspectVis.length];
            for (int i = 0; i < order.length; i++) order[i] = i;
            for (int i = order.length - 1; i > 0; i--) {
                int j = ThreadLocalRandom.current().nextInt(i + 1);
                int tmp = order[i];
                order[i] = order[j];
                order[j] = tmp;
            }
            for (int i = 0; i < remainder; i++) aspectVis[order[i]]++;
        }
    }

    void spendVis(int amount) {
        int spent = Math.min(bufferedVis, Math.max(0, amount));
        if (spent <= 0) {
            return;
        }
        int total = bufferedVis;
        bufferedVis -= spent;
        int taken = 0;
        for (int i = 0; i < aspectVis.length; i++) {
            int share = (int) ((long) aspectVis[i] * spent / total);
            share = Math.min(share, aspectVis[i]);
            aspectVis[i] -= share;
            taken += share;
        }
        // 取整会留下几点 vis，只有存量最大的那个吸收得下。
        int leftover = spent - taken;
        if (leftover > 0) {
            int largest = 0;
            for (int i = 1; i < aspectVis.length; i++) {
                if (aspectVis[i] > aspectVis[largest]) {
                    largest = i;
                }
            }
            aspectVis[largest] = Math.max(0, aspectVis[largest] - leftover);
        }
        reconcileAspectVis();
    }

    void reconcileAspectVis() {
        int sum = 0;
        for (int i = 0; i < aspectVis.length; i++) {
            aspectVis[i] = Math.clamp(aspectVis[i], 0, aspectCapacity());
            sum += aspectVis[i];
        }
        int difference = bufferedVis - sum;
        if (difference == 0) {
            return;
        }
        if (difference > 0) {
            // 跟平均入账一样先给最低的：全压在一个要素上，会有一根柱子比另外五根高。
            for (int i = 0; i < difference; i++) {
                aspectVis[lowestAspect()]++;
            }
            return;
        }
        int excess = -difference;
        while (excess > 0) {
            int largest = 0;
            for (int i = 1; i < aspectVis.length; i++) {
                if (aspectVis[i] > aspectVis[largest]) {
                    largest = i;
                }
            }
            int take = Math.min(excess, aspectVis[largest]);
            if (take <= 0) {
                break;
            }
            aspectVis[largest] -= take;
            excess -= take;
        }
    }

    void readNbt(CompoundTag input) {
        expanded = input.getBoolean(TAG_EXPANDED);
        int[] savedLocked = input.getIntArray(TAG_LOCKED);
        for (int i = 0; i < locked.length; i++) {
            locked[i] = !expanded && i < savedLocked.length
                    ? Math.clamp(savedLocked[i], 0, EXPANDED_ASPECT_CAPACITY - ASPECT_CAPACITY) : 0;
        }
        bufferedVis = Math.clamp(input.getInt(TAG_BUFFERED_VIS), 0, capacity());
        int[] savedAspects = input.getIntArray(TAG_ASPECT_VIS);
        if (savedAspects.length == aspectVis.length) {
            restoreAspects(savedAspects);
        } else {
            // 写于柱子拆分之前，没有拆分可恢复：把池子平均铺开。
            spreadEvenly(bufferedVis);
        }
    }

    void writeNbt(CompoundTag tag) {
        tag.putInt(TAG_BUFFERED_VIS, bufferedVis);
        tag.putIntArray(TAG_ASPECT_VIS, aspectVis);
        tag.putBoolean(TAG_EXPANDED, expanded);
        if (!expanded) tag.putIntArray(TAG_LOCKED, locked);
    }

    void readSync(CompoundTag input) {
        readNbt(input);
    }

    private void restoreAspects(int[] saved) {
        bufferedVis = 0;
        for (int i = 0; i < aspectVis.length; i++) {
            aspectVis[i] = Math.clamp(saved[i], 0, aspectCapacity());
            bufferedVis += aspectVis[i];
        }
    }
}
