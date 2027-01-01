package com.magicbee.ctnhmana.common.multiblock;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

/**
 * Gem inlay machine controller. Automates Apotheosis Gem Cutting Table rarity upgrades.
 */
public class IndustrialGemInlayMachine extends ManaMultiBlockMachine {

    @CN({
            "亮闪闪切割机",
            "自动化执行神话宝石切割台配方",
            "结构中需包含原版宝石切割台与1个魔力凝聚仓",
    })
    @EN({
            "亮闪闪切割机",
            "自动化执行神话宝石切割台配方",
            "结构中需包含原版宝石切割台与1个魔力凝聚仓",
    })
    public static Lang[] industrialGemInlayLang;

    public IndustrialGemInlayMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        this.hatch = getHatch();
        if (this.hatch == null) {
            onStructureInvalid();
        }
    }
}