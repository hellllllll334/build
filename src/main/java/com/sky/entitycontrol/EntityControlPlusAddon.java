package com.sky.entitycontrol;

import com.mojang.logging.LogUtils;
import com.sky.entitycontrol.modules.EntityControlPlus;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.slf4j.Logger;

public class EntityControlPlusAddon extends MeteorAddon {
    public static final Logger LOG = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        LOG.info("Initializing Entity Control+");
        Modules.get().add(new EntityControlPlus());
    }

    @Override
    public String getPackage() {
        return "com.sky.entitycontrol";
    }
}
