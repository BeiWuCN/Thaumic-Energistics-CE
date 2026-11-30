package com.beiwu.thaumicenergistics_ce.client.gui;

import appeng.api.config.RedstoneMode;
import appeng.api.config.Settings;
import appeng.api.config.YesNo;
import appeng.client.gui.NumberEntryType;
import appeng.client.gui.implementations.UpgradeableScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.NumberEntryWidget;
import appeng.client.gui.widgets.ServerSettingToggleButton;
import appeng.client.gui.widgets.SettingToggleButton;
import appeng.core.definitions.AEItems;
import com.beiwu.thaumicenergistics_ce.menu.MenuEssentiaLevelEmitter;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * 源质发信器的界面：阈值输入框加红石模式开关；插了合成卡就换成合成模式开关。
 * <p>样式文档只画得出静态控件，数字框和模式按钮是 AE2 的界面类在 Java 里加的，所以这里照
 * {@code StorageLevelEmitterScreen} 的做法补一遍，不这么写界面上就只剩下那个配置槽。
 * <p>要素靠往配置槽里塞一只装着源质的安瓿/罐来指定，见 {@code EssentiaFilterSlot}。
 */
public class ScreenEssentiaLevelEmitter extends UpgradeableScreen<MenuEssentiaLevelEmitter> {

    private final SettingToggleButton<RedstoneMode> redstoneMode =
            new ServerSettingToggleButton<>(Settings.REDSTONE_EMITTER, RedstoneMode.LOW_SIGNAL);

    private final SettingToggleButton<YesNo> craftingMode =
            new ServerSettingToggleButton<>(Settings.CRAFT_VIA_REDSTONE, YesNo.NO);

    private final NumberEntryWidget level;

    public ScreenEssentiaLevelEmitter(
            MenuEssentiaLevelEmitter menu, Inventory playerInventory, Component title, ScreenStyle style) {
        super(menu, playerInventory, title, style);
        addToLeftToolbar(redstoneMode);
        addToLeftToolbar(craftingMode);
        level = widgets.addNumberEntryWidget("level", NumberEntryType.UNITLESS);
        level.setTextFieldStyle(style.getWidget("levelInput"));
        level.setLongValue(menu.getReportingValue());
        level.setOnChange(this::saveReportingValue);
        level.setOnConfirm(this::onClose);
    }

    @Override
    protected void updateBeforeRender() {
        super.updateBeforeRender();
        // 装了合成卡，红石不再看阈值：输入框和红石开关一起收起，只留合成模式开关。
        // 拔掉卡要能换回来，所以每帧都重算，不缓存。
        boolean crafting = menu.hasUpgrade(AEItems.CRAFTING_CARD);
        level.setActive(!crafting);
        redstoneMode.active = !crafting;
        redstoneMode.setVisibility(!crafting);
        redstoneMode.set(menu.getRedStoneMode());
        craftingMode.set(menu.getCraftingMode());
        craftingMode.setVisibility(crafting);
    }

    private void saveReportingValue() {
        level.getLongValue().ifPresent(menu::setValue);
    }
}
