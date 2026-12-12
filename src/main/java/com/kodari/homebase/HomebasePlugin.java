package com.kodari.homebase;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class HomebasePlugin extends JavaPlugin {
    private HomeManager homeManager;
    private KitManager kitManager;
    private ControlPanel controlPanel;
    private BuildTools buildTools;
    private BotManager botManager;
    private SmpModeManager smpModeManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        homeManager = new HomeManager(this);
        kitManager = new KitManager(this);
        controlPanel = new ControlPanel(this);
        buildTools = new BuildTools(this);
        botManager = new BotManager(this);
        smpModeManager = new SmpModeManager(this);

        getServer().getPluginManager().registerEvents(controlPanel, this);
        getServer().getPluginManager().registerEvents(buildTools, this);
        getServer().getPluginManager().registerEvents(botManager, this);
        getServer().getPluginManager().registerEvents(smpModeManager, this);

        getCommand("hb").setExecutor(new HomebaseCommand(this));
        HomeCommand homeCommand = new HomeCommand(this);
        getCommand("home").setExecutor(homeCommand);
        getCommand("sethome").setExecutor(homeCommand);
        getCommand("delhome").setExecutor(homeCommand);
        getCommand("homes").setExecutor(homeCommand);
        getCommand("kit").setExecutor(new KitCommand(this));
        getCommand("bot").setExecutor(new BotCommand(this));
        getCommand("smp").setExecutor(new SmpCommand(this));
        getLogger().info("Homebase enabled.");
    }

    public boolean isModuleEnabled(String module) {
        return getConfig().getBoolean("modules." + module, true);
    }

    public void setModuleEnabled(String module, boolean enabled) {
        getConfig().set("modules." + module, enabled);
        saveConfig();
    }

    public HomeManager getHomeManager() {
        return homeManager;
    }

    public KitManager getKitManager() {
        return kitManager;
    }

    public ControlPanel getControlPanel() {
        return controlPanel;
    }

    public BuildTools getBuildTools() {
        return buildTools;
    }

    public BotManager getBotManager() {
        return botManager;
    }

    public SmpModeManager getSmpModeManager() {
        return smpModeManager;
    }
}