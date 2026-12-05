package com.beiwu.thaumicenergistics_ce.blockentity.alchemyprovider;

import appeng.api.config.Actionable;
import com.beiwu.thaumicenergistics_ce.integration.ae2.EssentiaRefundSource;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKey;

/**
 * 把供应器当 ME 物品栏看：网格往里塞的东西，由供应器交给外界。
 * 塞进来的源质落在缓冲里，正往外走，网络既取不回也不该把它算作库存；
 * 因此这里只接受插入，任何形式的"有多少"都答空。
 */
final class AlchemyProviderStorage implements MEStorage {

    private final BlockEntityAlchemyProvider provider;

    AlchemyProviderStorage(BlockEntityAlchemyProvider provider) {
        this.provider = provider;
    }

    @Override
    public long insert(
            AEKey what,
            long amount,
            Actionable mode,
            IActionSource source) {
        if (source instanceof EssentiaRefundSource || !(what instanceof AEssentiaKey key) || amount <= 0) {
            return 0;
        }
        Holder<IAspect> aspect = key.resolveAspect();
        if (aspect == null) {
            return 0;
        }
        return provider.insert(aspect, clamp(amount), mode.isSimulate());
    }

    @Override
    public long extract(
            AEKey what,
            long amount,
            Actionable mode,
            IActionSource source) {
        return 0;
    }

    /**
     * 缓冲里的源质正在送往邻居，网络取不走；报成可提取量只会让终端显示一个取不到的库存，
     * 自动化据此判断"网络有料"后空转。故对外恒为空。
     */
    @Override
    public void getAvailableStacks(KeyCounter out) {
        // 缓冲是中转点，不是存储。
    }

    @Override
    public Component getDescription() {
        return Component.translatable(
                "block.thaumicenergistics_ce.alchemy_provider");
    }

    /** 缓冲以 int 计量；单次 AE 插入本来也超不过一个要素槽允许的量。 */
    private static int clamp(long amount) {
        return (int) Math.min(amount, Integer.MAX_VALUE);
    }
}
