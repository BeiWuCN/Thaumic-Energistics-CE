package com.beiwu.thaumicenergisticsce.integration.ae2.interfaces;

import appeng.api.stacks.AEKey;
import appeng.util.ConfigInventory;
import java.util.ArrayList;
import java.util.List;
import com.beiwu.thaumicenergisticsce.integration.ae2.AEssentiaKey;

public final class EssentiaInterfaceRows {

    private EssentiaInterfaceRows() {}

    /** 配置行归约成源质键；空结果代表「完全没有过滤」。 */
    public static List<AEKey> whitelist(ConfigInventory row) {
        List<AEKey> listed = new ArrayList<>();
        for (int slot = 0; slot < row.size(); slot++) {
            AEKey key = row.getKey(slot);
            if (key instanceof AEssentiaKey) {
                listed.add(key);
            }
        }
        return listed;
    }

    /**
     * 配置行放不放某个键进来。空行就是没过滤：不是源质的条目从不计数，
     * 故只放物品或流体的行跟空行一样。
     */
    public static boolean mayEnter(List<AEKey> allowed, AEKey key) {
        boolean filtered = false;
        for (AEKey entry : allowed) {
            if (!(entry instanceof AEssentiaKey)) {
                continue;
            }
            filtered = true;
            if (entry.equals(key)) {
                return true;
            }
        }
        return !filtered;
    }
}
