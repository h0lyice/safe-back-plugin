package h0lyice.SafeBack;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class SafeBackPlugin extends JavaPlugin {
	private BackManager backManager;

	@Override
	public void onEnable() {
		saveDefaultConfig();

		this.backManager = new BackManager(this);

		getServer().getPluginManager().registerEvents(
			new BackListener(this, backManager),
			this
		);

		PluginCommand backCmd = getCommand("back");
		if (backCmd == null) {
			getLogger().severe("Failed to register /back command.");
			return;
		}
		
		backCmd.setExecutor(new BackCommand(this, backManager));
	}
}
