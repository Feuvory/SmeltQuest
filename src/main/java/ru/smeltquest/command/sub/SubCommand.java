package ru.smeltquest.command.sub;

import org.bukkit.command.CommandSender;

import java.util.List;

/**
 * Контракт подкоманды /smeltquest.
 */
public interface SubCommand {

    /** Имя подкоманды (то, что идёт первым аргументом). */
    String getName();

    /** Краткое описание для /sq help. */
    String getDescription();

    /** Синтаксис использования. */
    String getUsage();

    /** Право доступа (null = достаточно smeltquest.admin по умолчанию). */
    default String getPermission() {
        return null;
    }

    void execute(CommandSender sender, String[] args);

    /** Подсказки для таб-комплита (args — полный массив аргументов после /sq). */
    default List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}
