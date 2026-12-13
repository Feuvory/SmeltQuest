package ru.smeltquest.service;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredServiceProvider;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.quest.Quest;
import ru.smeltquest.util.ColorUtil;

/**
 * Выдача наград за квесты.
 * <p>
 * Поддерживаемые форматы строки награды:
 * <ul>
 *   <li>[item] MATERIAL количество — выдать предмет</li>
 *   <li>[xp] количество — опыт</li>
 *   <li>[vault] сумма — деньги через Vault (если установлен)</li>
 *   <li>[message] текст — личное сообщение игроку</li>
 *   <li>[broadcast] текст — объявление на сервер</li>
 *   <li>любая другая строка — выполняется как консольная команда (%player% = ник)</li>
 * </ul>
 */
public final class RewardService {

    private final SmeltQuestPlugin plugin;
    private Economy economy;

    public RewardService(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
        if (plugin.getServer().getPluginManager().getPlugin("Vault") != null) {
            RegisteredServiceProvider<Economy> rsp =
                    plugin.getServer().getServicesManager().getRegistration(Economy.class);
            if (rsp != null) {
                this.economy = rsp.getProvider();
                plugin.getLogger().info("Vault подключён — награды [vault] доступны.");
            }
        }
    }

    /** Выдать все награды квеста. Выполняется синхронно. */
    public void grantRewards(Player player, Quest quest) {
        for (String reward : quest.getRewards()) {
            grant(player, reward);
        }
    }

    /**
     * Выполнить список действий (используется модулями-аддонами). Форматы строк те же, что у наград.
     * Подстановки: %player% — ник, %quest% — название квеста, %id% — ID квеста, %amount% — требуемое количество.
     */
    public void runActions(Player player, Quest quest, java.util.List<String> actions) {
        for (String action : actions) {
            if (action == null || action.isBlank()) {
                continue;
            }
            String line = action.trim();
            String lower = line.toLowerCase();
            // В сообщения подставляем цветное название, в команды — без цветовых кодов
            boolean chat = lower.startsWith("[message]") || lower.startsWith("[broadcast]");
            String questName = chat ? quest.getColoredName() : ColorUtil.strip(quest.getName());
            grant(player, line.replace("%player%", player.getName())
                    .replace("%quest%", questName)
                    .replace("%id%", quest.getId())
                    .replace("%amount%", String.valueOf(quest.getAmount())));
        }
    }

    private void grant(Player player, String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        String line = raw.trim();
        String lower = line.toLowerCase();

        if (lower.startsWith("[item]")) {
            giveItem(player, line.substring(6).trim());
        } else if (lower.startsWith("[xp]")) {
            try {
                int amount = Integer.parseInt(line.substring(4).trim());
                player.giveExp(amount);
            } catch (NumberFormatException e) {
                plugin.getLogger().warning("Некорректная награда [xp]: " + line);
            }
        } else if (lower.startsWith("[vault]")) {
            if (economy != null) {
                try {
                    double amount = Double.parseDouble(line.substring(7).trim());
                    economy.depositPlayer(player, amount);
                } catch (NumberFormatException e) {
                    plugin.getLogger().warning("Некорректная награда [vault]: " + line);
                }
            } else {
                plugin.getLogger().warning("Награда [vault] пропущена — Vault не установлен: " + line);
            }
        } else if (lower.startsWith("[message]")) {
            player.sendMessage(ColorUtil.color(line.substring(9).trim()));
        } else if (lower.startsWith("[broadcast]")) {
            Bukkit.broadcastMessage(ColorUtil.color(line.substring(11).trim()));
        } else {
            // Обычная консольная команда
            String command = line.replace("%player%", player.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        }
    }

    private void giveItem(Player player, String args) {
        String[] parts = args.split("\\s+");
        if (parts.length == 0) {
            return;
        }
        Material material = Material.matchMaterial(parts[0]);
        if (material == null) {
            plugin.getLogger().warning("Неизвестный материал в награде [item]: " + args);
            return;
        }
        int amount = 1;
        if (parts.length > 1) {
            try {
                amount = Integer.parseInt(parts[1]);
            } catch (NumberFormatException ignored) {
            }
        }
        ItemStack item = new ItemStack(material, amount);
        player.getInventory().addItem(item).values()
                .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
    }
}
