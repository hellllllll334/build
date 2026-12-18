package com.sky.autoverify;

import com.sky.autoverify.modules.AutoVerifyLink;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Modules;

public class AutoVerifyAddon extends MeteorAddon {
    @Override
    public void onInitialize() {
        Modules.get().add(new AutoVerifyLink());
    }

    @Override
    public String getPackage() {
        return "com.sky.autoverify";
    }
}
