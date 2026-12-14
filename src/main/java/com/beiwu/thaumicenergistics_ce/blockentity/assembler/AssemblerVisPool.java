package com.beiwu.thaumicenergistics_ce.blockentity.assembler;

import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import java.util.Arrays;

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

    private static final String TAG_BUFFERED_VIS = "BufferedVis";
    private static final String TAG_ASPECT_VIS = "AspectVis";

    private int bufferedVis;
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

    void bankVis(int amount, int primalIndex) {
        if (amount <= 0 || primalIndex < 0 || primalIndex >= aspectVis.length) {
            return;
        }
        amount = Math.min(amount, aspectCapacity() - aspectVis[primalIndex]);
        aspectVis[primalIndex] += amount;
        bufferedVis += amount;
    }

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
            for (int i = 0; i < aspectVis.length && amount > 0; i++) {
                if ((excluded & (1 << i)) == 0 && aspectVis[i] == lowest) {
                    bankVis(step, i);
                    amount -= step;
                }
            }
        }
    }

    private int lowestAspect() {
        int lowest = 0;
        for (int i = 1; i < aspectVis.length; i++) {
            if (aspectVis[i] < aspectVis[lowest]) {
                lowest = i;
            }
        }
        return lowest;
    }

    void spreadEvenly(int amount) {
        Arrays.fill(aspectVis, 0);
        int base = amount / aspectVis.length;
        int remainder = amount % aspectVis.length;
        for (int i = 0; i < aspectVis.length; i++) {
            aspectVis[i] = base + (i < remainder ? 1 : 0);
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

    void readNbt(ValueInput input) {
        expanded = input.getBooleanOr(TAG_EXPANDED, false);
        int[] savedLocked = input.getIntArray(TAG_LOCKED).orElse(new int[0]);
        for (int i = 0; i < locked.length; i++) {
            locked[i] = !expanded && i < savedLocked.length
                    ? Math.clamp(savedLocked[i], 0, EXPANDED_ASPECT_CAPACITY - ASPECT_CAPACITY) : 0;
        }
        bufferedVis = Math.clamp(input.getIntOr(TAG_BUFFERED_VIS, 0), 0, capacity());
        int[] savedAspects = input.getIntArray(TAG_ASPECT_VIS).orElse(new int[0]);
        if (savedAspects.length == aspectVis.length) {
            restoreAspects(savedAspects);
        } else {
            spreadEvenly(bufferedVis);
        }
    }

    void writeNbt(ValueOutput output) {
        output.putInt(TAG_BUFFERED_VIS, bufferedVis);
        output.putIntArray(TAG_ASPECT_VIS, aspectVis);
        output.putBoolean(TAG_EXPANDED, expanded);
        if (!expanded) output.putIntArray(TAG_LOCKED, locked);
    }

    void readSync(ValueInput input) {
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
