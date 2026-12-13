package ru.smeltquest.module;

import java.io.File;
import java.util.List;

/**
 * Загруженный модуль-аддон (один файл {@code .yml} из папки SmeltQuest-Addons).
 */
public final class AddonModule {

    private final String name;
    private final String version;
    private final List<String> authors;
    private final String description;
    private final File file;
    private final boolean enabled;
    private final List<String> conditionIds;
    private final List<EventRule> completeRules;

    AddonModule(String name, String version, List<String> authors, String description, File file,
                boolean enabled, List<String> conditionIds, List<EventRule> completeRules) {
        this.name = name;
        this.version = version;
        this.authors = List.copyOf(authors);
        this.description = description;
        this.file = file;
        this.enabled = enabled;
        this.conditionIds = List.copyOf(conditionIds);
        this.completeRules = List.copyOf(completeRules);
    }

    public String getName() {
        return name;
    }

    public String getVersion() {
        return version;
    }

    public List<String> getAuthors() {
        return authors;
    }

    public String getDescription() {
        return description;
    }

    public File getFile() {
        return file;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** ID условий, которые модуль добавил в реестр. */
    public List<String> getConditionIds() {
        return conditionIds;
    }

    public int getRuleCount() {
        return completeRules.size();
    }

    List<EventRule> getCompleteRules() {
        return completeRules;
    }
}
