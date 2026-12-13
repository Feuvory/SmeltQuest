package ru.smeltquest.editor;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.quest.Quest;
import ru.smeltquest.quest.QuestManager;
import ru.smeltquest.util.ColorUtil;
import ru.smeltquest.util.ItemBuilder;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Визуальный внутриигровой редактор квестов.
 * <p>
 * Слоты редактора (инвентарь 27):
 * <ul>
 *   <li>10 — название (клик → ввод в чат)</li>
 *   <li>11 — тип задания (клик → переключение)</li>
 *   <li>12 — материал цели (клик с предметом в руке → взять из руки)</li>
 *   <li>13 — количество (ЛКМ +1 / Shift +10, ПКМ -1 / Shift -10)</li>
 *   <li>14 — цепочка (клик → переключение между квестами)</li>
 *   <li>15 — кулдаун, секунды (ЛКМ +60 / Shift +600, ПКМ -60 / Shift -600)</li>
 *   <li>16 — награды (клик → ввод команды в чат; Shift+клик — очистить)</li>
 *   <li>17 — инструмент/оружие в руке (клик с предметом в руке; Shift+клик — снять ограничение)</li>
 *   <li>22 — сохранить (записывает файл и перезагружает квесты)</li>
 *   <li>23 — удалить квест (двойной клик для подтверждения)</li>
 * </ul>
 */
public final class EditorManager {

    public static final int SLOT_NAME = 10;
    public static final int SLOT_TYPE = 11;
    public static final int SLOT_MATERIAL = 12;
    public static final int SLOT_AMOUNT = 13;
    public static final int SLOT_CHAIN = 14;
    public static final int SLOT_COOLDOWN = 15;
    public static final int SLOT_REWARDS = 16;
    public static final int SLOT_TOOL = 17;
    public static final int SLOT_SAVE = 22;
    public static final int SLOT_DELETE = 23;

    private enum InputType {NAME, REWARD}

    /** Сессия редактирования: квест + флаг подтверждения удаления. */
    private static final class Session {
        private final Quest quest;
        private boolean deleteConfirm;

        Session(Quest quest) {
            this.quest = quest;
        }
    }

    private final SmeltQuestPlugin plugin;
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, InputType> chatInputs = new ConcurrentHashMap<>();
    /** Игроки, у которых сейчас происходит принудительное переоткрытие GUI. */
    private final Map<UUID, Boolean> reopening = new ConcurrentHashMap<>();

    public EditorManager(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    // ---------------------------------------------------------------- список

    public void openQuestList(Player player) {
        List<Quest> quests = new ArrayList<>(plugin.getQuestManager().getQuests());
        int size = Math.max(9, ((Math.min(quests.size(), 45) / 9) + 1) * 9);
        Inventory inventory = Bukkit.createInventory(
                new EditorHolder(EditorHolder.Mode.QUEST_LIST, null), size,
                ColorUtil.color("&8SmeltQuest — редактор"));

        int slot = 0;
        for (Quest quest : quests) {
            Material icon = quest.getTargetMaterial() != null
                    ? quest.getTargetMaterial() : Material.PAPER;
            List<String> lore = new ArrayList<>();
            lore.add("&7ID: &f" + quest.getId());
            lore.add("&7Тип: &f" + quest.getType().getDisplayName()
                    + " &8(" + quest.getType().name() + ")");
            lore.add("&7Цель: &f" + quest.getTarget() + " &7x" + quest.getAmount());
            if (quest.hasTool()) {
                lore.add("&7Инструмент: &f" + quest.getTool());
            }
            lore.add("");
            lore.add("&a▶ Клик — открыть редактор");
            inventory.setItem(slot++, new ItemBuilder(icon)
                    .name("&e" + quest.getColoredName())
                    .lore(lore)
                    .build());
        }
        if (quests.isEmpty()) {
            inventory.setItem(4, new ItemBuilder(Material.BARRIER)
                    .name("&cКвестов нет")
                    .lore("&7Создайте: &f/sq create <id>")
                    .build());
        }
        player.openInventory(inventory);
    }

    // ---------------------------------------------------------------- редактор

    public void openEditor(Player player, Quest quest) {
        sessions.put(player.getUniqueId(), new Session(quest));
        refresh(player);
    }

    /** Перерисовать инвентарь редактирования. */
    public void refresh(Player player) {
        Session session = sessions.get(player.getUniqueId());
        if (session == null) {
            return;
        }
        Quest quest = session.quest;
        reopening.put(player.getUniqueId(), Boolean.TRUE);

        Inventory inventory = Bukkit.createInventory(
                new EditorHolder(EditorHolder.Mode.QUEST_EDIT, quest.getId()), 27,
                ColorUtil.color("&8Редактор: &f" + quest.getId()));

        inventory.setItem(SLOT_NAME, new ItemBuilder(Material.NAME_TAG)
                .name("&eНазвание квеста")
                .lore("&7Сейчас: &f" + quest.getColoredName(),
                        "&a▶ Клик — ввести новое название в чат")
                .build());

        inventory.setItem(SLOT_TYPE, new ItemBuilder(Material.BOOK)
                .name("&eТип задания")
                .lore("&7Сейчас: &f" + quest.getType().getDisplayName()
                                + " &8(" + quest.getType().name() + ")",
                        "&a▶ Клик — переключить тип")
                .build());

        Material targetMaterial = quest.getTargetMaterial();
        inventory.setItem(SLOT_MATERIAL, new ItemBuilder(
                        targetMaterial != null ? targetMaterial : Material.BARRIER)
                .name("&eМатериал цели")
                .lore("&7Сейчас: &f" + quest.getTarget(),
                        "&a▶ Клик с предметом в основной руке",
                        "&7   — взять материал из руки",
                        "&c✖ Клик с пустой рукой — ничего не изменит")
                .build());

        inventory.setItem(SLOT_AMOUNT, new ItemBuilder(Material.IRON_NUGGET)
                .name("&eНеобходимое количество")
                .lore("&7Сейчас: &f" + quest.getAmount(),
                        "&aЛКМ &7+1   &aShift+ЛКМ &7+10",
                        "&cПКМ &7-1   &cShift+ПКМ &7-10")
                .amount(Math.min(64, quest.getAmount()))
                .build());

        inventory.setItem(SLOT_CHAIN, new ItemBuilder(Material.ARROW)
                .name("&eЦепочка квестов")
                .lore("&7Сейчас: &f" + (quest.hasChain() ? quest.getChainAfter() : "нет"),
                        "&a▶ Клик — выбрать предыдущий квест")
                .build());

        inventory.setItem(SLOT_COOLDOWN, new ItemBuilder(Material.CLOCK)
                .name("&eКулдаун (секунды)")
                .lore("&7Сейчас: &f" + (quest.getCooldownSeconds() == 0
                                ? "одноразовый" : quest.getCooldownSeconds() + " сек."),
                        "&aЛКМ &7+60 сек.   &aShift+ЛКМ &7+600 сек.",
                        "&cПКМ &7-60 сек.   &cShift+ПКМ &7-600 сек.")
                .build());

        List<String> rewardLore = new ArrayList<>();
        rewardLore.add("&7Сейчас: &f" + quest.getRewards().size() + " наград(ы)");
        for (String reward : quest.getRewards()) {
            rewardLore.add("&8• &7" + reward);
        }
        rewardLore.add("");
        rewardLore.add("&a▶ Клик — добавить награду через чат");
        rewardLore.add("&cShift+клик — очистить все награды");
        inventory.setItem(SLOT_REWARDS, new ItemBuilder(Material.COMMAND_BLOCK)
                .name("&eНаграды")
                .lore(rewardLore)
                .build());

        inventory.setItem(SLOT_TOOL, new ItemBuilder(toolIcon(quest))
                .name("&eИнструмент / оружие")
                .lore("&7Сейчас: &f" + (quest.hasTool() ? quest.getTool() : "любой"),
                        "&a▶ Клик с предметом в основной руке",
                        "&7   — засчитывать, только если он в руке",
                        "&cShift+клик — снять ограничение")
                .build());

        inventory.setItem(SLOT_SAVE, new ItemBuilder(Material.LIME_DYE)
                .name("&a&lСохранить квест")
                .lore("&7Запишет файл и перезагрузит квесты")
                .glow(true)
                .build());

        inventory.setItem(SLOT_DELETE, new ItemBuilder(Material.BARRIER)
                .name(session.deleteConfirm ? "&c&lТочно удалить? Кликни ещё раз" : "&cУдалить квест")
                .lore("&7Файл квеста будет удалён безвозвратно")
                .build());

        player.openInventory(inventory);
    }

    // ---------------------------------------------------------------- клики

    public void handleClick(Player player, int slot, ClickType click) {
        Session session = sessions.get(player.getUniqueId());
        if (session == null) {
            return;
        }
        Quest quest = session.quest;
        boolean left = click.isLeftClick();
        boolean shift = click.isShiftClick();
        int step = shift ? 10 : 1;

        switch (slot) {
            case SLOT_NAME -> {
                requestChatInput(player, InputType.NAME);
                player.closeInventory();
                plugin.getMessageManager().send(player, "editor-enter-name");
            }
            case SLOT_TYPE -> {
                quest.setType(quest.getType().next());
                refresh(player);
            }
            case SLOT_MATERIAL -> {
                ItemStack hand = player.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    plugin.getMessageManager().send(player, "editor-empty-hand",
                            "%material%", quest.getTarget());
                } else {
                    quest.setTarget(hand.getType().name());
                    refresh(player);
                }
            }
            case SLOT_AMOUNT -> {
                quest.setAmount(quest.getAmount() + (left ? step : -step));
                refresh(player);
            }
            case SLOT_CHAIN -> {
                cycleChain(quest);
                refresh(player);
            }
            case SLOT_COOLDOWN -> {
                long stepSeconds = shift ? 600 : 60;
                quest.setCooldownSeconds(quest.getCooldownSeconds() + (left ? stepSeconds : -stepSeconds));
                refresh(player);
            }
            case SLOT_REWARDS -> {
                if (shift) {
                    quest.getRewards().clear();
                    refresh(player);
                } else {
                    requestChatInput(player, InputType.REWARD);
                    player.closeInventory();
                    plugin.getMessageManager().send(player, "editor-enter-reward");
                }
            }
            case SLOT_TOOL -> {
                if (shift) {
                    quest.setTool("");
                    refresh(player);
                } else {
                    ItemStack hand = player.getInventory().getItemInMainHand();
                    if (hand.getType().isAir()) {
                        plugin.getMessageManager().send(player, "editor-empty-hand-tool",
                                "%tool%", quest.hasTool() ? quest.getTool() : "любой");
                    } else {
                        quest.setTool(hand.getType().name());
                        refresh(player);
                    }
                }
            }
            case SLOT_SAVE -> {
                saveQuest(player, quest);
            }
            case SLOT_DELETE -> {
                if (!session.deleteConfirm) {
                    session.deleteConfirm = true;
                    refresh(player);
                } else {
                    plugin.getQuestManager().removeQuest(quest.getId());
                    sessions.remove(player.getUniqueId());
                    player.closeInventory();
                    plugin.getMessageManager().send(player, "quest-removed", "%id%", quest.getId());
                }
            }
            default -> {
                // остальные слоты неактивны
            }
        }
    }

    /** Иконка слота инструмента: сам предмет, если он один и однозначный, иначе железный меч. */
    private Material toolIcon(Quest quest) {
        if (quest.hasTool() && !quest.getTool().contains(",")) {
            Material material = Material.matchMaterial(quest.getTool());
            if (material != null && !material.isAir()) {
                return material;
            }
        }
        return Material.IRON_SWORD;
    }

    /** Переключение цепочки: нет → квест1 → квест2 → ... → нет. */
    private void cycleChain(Quest quest) {
        QuestManager manager = plugin.getQuestManager();
        List<String> ids = manager.getQuests().stream()
                .map(Quest::getId)
                .filter(id -> !id.equals(quest.getId()))
                .toList();
        if (ids.isEmpty()) {
            quest.setChainAfter("");
            return;
        }
        if (!quest.hasChain()) {
            quest.setChainAfter(ids.get(0));
            return;
        }
        int index = ids.indexOf(quest.getChainAfter());
        if (index < 0 || index == ids.size() - 1) {
            quest.setChainAfter(""); // замкнуть цикл на «нет»
        } else {
            quest.setChainAfter(ids.get(index + 1));
        }
    }

    private void saveQuest(Player player, Quest quest) {
        try {
            quest.saveTo(new File(plugin.getQuestsFolder(), quest.getId() + ".yml"));
            plugin.getQuestManager().reload();
            sessions.remove(player.getUniqueId());
            player.closeInventory();
            plugin.getMessageManager().send(player, "editor-saved", "%id%", quest.getId());
        } catch (Exception e) {
            plugin.getMessageManager().send(player, "editor-save-error", "%error%", e.getMessage());
            plugin.getLogger().warning("Ошибка сохранения квеста из редактора: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- ввод в чат

    private void requestChatInput(Player player, InputType type) {
        chatInputs.put(player.getUniqueId(), type);
    }

    /**
     * Обработать сообщение чата, если игрок находится в режиме ввода.
     *
     * @return true — сообщение поглощено редактором
     */
    public boolean handleChat(Player player, String message) {
        InputType type = chatInputs.remove(player.getUniqueId());
        if (type == null) {
            return false;
        }
        if (message.equalsIgnoreCase("отмена")) {
            plugin.getMessageManager().send(player, "editor-cancelled");
            reopen(player);
            return true;
        }
        Session session = sessions.get(player.getUniqueId());
        if (session == null) {
            return true;
        }
        if (type == InputType.NAME) {
            session.quest.setName(message);
        } else if (type == InputType.REWARD) {
            session.quest.getRewards().add(message);
        }
        reopen(player);
        return true;
    }

    private void reopen(Player player) {
        Session session = sessions.get(player.getUniqueId());
        if (session != null) {
            refresh(player);
        }
    }

    /** Закрытие инвентаря: если это не переоткрытие — завершить сессию. */
    public void handleClose(Player player) {
        if (reopening.remove(player.getUniqueId()) != null) {
            return; // это собственное переоткрытие GUI
        }
        sessions.remove(player.getUniqueId());
        chatInputs.remove(player.getUniqueId());
    }

    /** Клик по списку квестов: открыть редактор выбранного квеста. */
    public void handleListClick(Player player, int slot) {
        ItemStack item = player.getOpenInventory().getTopInventory().getItem(slot);
        if (item == null || item.getType().isAir()) {
            return;
        }
        // ID квеста достаём из lore первой строки: "&7ID: &f<id>"
        if (item.hasItemMeta() && item.getItemMeta().hasLore()
                && item.getItemMeta().getLore() != null) {
            for (String line : item.getItemMeta().getLore()) {
                String stripped = ColorUtil.strip(line);
                if (stripped.startsWith("ID: ")) {
                    Quest quest = plugin.getQuestManager().getQuest(stripped.substring(4).trim());
                    if (quest != null) {
                        openEditor(player, quest);
                    }
                    return;
                }
            }
        }
    }
}
