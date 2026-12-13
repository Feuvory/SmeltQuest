<div align="center">

# ⛏️ SmeltQuest

**Квестовая система для Purpur/Paper 1.21.4+ в стиле «Джамшута» с ReallyWorld — без голограмм, боссбаров и скорбордов. Только логика, PlaceholderAPI и интеграции.**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.4%2B-4CAF50?style=for-the-badge&logo=minecraft)](https://purpur.pl3x.net/)
[![Java](https://img.shields.io/badge/Java-21%2B-ED8B00?style=for-the-badge&logo=openjdk)](https://adoptium.net/)
[![Purpur](https://img.shields.io/badge/Core-Purpur%2FPaper-blue?style=for-the-badge)](https://repo.purpurmc.org/)
[![License](https://img.shields.io/badge/License-MIT-yellow?style=for-the-badge)](LICENSE)

</div>

---

## ✨ Возможности

- **7 типов заданий:** `PLANT` (посадить), `FISH` (выловить), `BRING` (принести NPC), `BREAK` (сломать), `KILL` (убить), `CRAFT` (скрафтить), `EAT` (съесть)
- **Условия «чем»** — квест засчитывается, только если в руке нужный предмет: *«Убить 32 зомби железным мечом»*, *«Вскопать 32 камня железной киркой»* (поле `tool`, маски вроде `*_SWORD`)
- **Аддоны-модули в `.yml`** — папка `SmeltQuest-Addons`: свои именованные условия для квестов и действия при выполнении квеста, без программирования ([подробнее](SmeltQuest-Addons/README.md))
- **Цепочки квестов** — пока не выполнишь первый, второй недоступен (как у Джамшута)
- **Кулдауны** — ежедневные (`86400`) или одноразовые (`0`) квесты
- **Защита от абуза** — блоки, поставленные игроком, не засчитываются; пересадка сломанной грядки не считается; посадка только на валидную почву
- **SQLite / MySQL** — хранение прогресса, все операции с БД **асинхронно** (не просаживает TPS)
- **Визуальный редактор** `/sq editor` — полное редактирование квестов прямо в игре
- **Интеграции:** PlaceholderAPI (мягкая зависимость), Vault (награды деньгами), FancyNpcs и DeluxeMenus (через команды и плейсхолдеры)
- **HEX-цвета** `&#RRGGBB` и классические `&` во всех сообщениях

## 📦 Установка

1. Скачайте `SmeltQuest-x.x.x.jar` из [Releases](../../releases)
2. Положите в папку `plugins/`
3. Перезапустите сервер (Purpur/Paper **1.21.4+**, Java **21+**)
4. Настройте квесты в `plugins/SmeltQuest/Quests/*.yml` — файл `example.yml` содержит **полную документацию** по настройке (при первом запуске рядом кладутся и готовые квесты `iron_sword_zombies.yml` и `iron_pickaxe_stone.yml`)
5. *(по желанию)* Модули-аддоны — `.yml` в `plugins/SmeltQuest/SmeltQuest-Addons/` (при первом запуске там появятся `example.yml` с полной документацией и готовые модули, исходники — в [SmeltQuest-Addons](SmeltQuest-Addons))

## 🎮 Команды

| Команда | Описание | Право |
|---|---|---|
| `/sq reload` | Перезагрузка конфигурации и квестов | `smeltquest.admin` |
| `/sq list` | Список всех загруженных квестов | `smeltquest.admin` |
| `/sq create <id>` | Создать квест из шаблона | `smeltquest.admin` |
| `/sq remove <id>` | Удалить квест и его файл | `smeltquest.admin` |
| `/sq editor` | Визуальный редактор квестов в игре | `smeltquest.admin` |
| `/sq give <игрок> <id>` | Сдать ресурсы по BRING-квесту | `smeltquest.give` |
| `/sq give true [id]` | То же от имени игрока (для DeluxeMenus) | `smeltquest.give` |
| `/sq start <игрок> <id>` | Принудительно выдать квест (для FancyNpcs) | `smeltquest.admin` |
| `/sq addons [reload]` | Список модулей-аддонов / их перезагрузка | `smeltquest.admin` |

## 🔗 Плейсхолдеры PlaceholderAPI

| Плейсхолдер | Описание |
|---|---|
| `%smeltquest_progress_<id>%` | Текущий прогресс |
| `%smeltquest_required_<id>%` | Необходимое количество |
| `%smeltquest_percent_<id>%` | Процент выполнения (0–100) |
| `%smeltquest_status_<id>%` | Доступен / В процессе / Выполнен / Перезарядка / Недоступен |
| `%smeltquest_tool_<id>%` | Требуемый предмет в руке (или «любой») |
| `%smeltquest_active_name%` | Название активного квеста |
| `%smeltquest_active_progress%` | Прогресс активного квеста (`3/10`) |

## 🧩 Интеграция с FancyNpcs и DeluxeMenus

**FancyNpcs** — выдача квеста по клику по NPC:
```
/npc action add Джамшут LEFT_CLICK_CONSOLE smeltmenu
# или напрямую:
/npc action add Джамшут LEFT_CLICK_CONSOLE sq start %player% farm1
```

**DeluxeMenus** — готовый пример меню сдачи ресурсов с иконками, меняющими вид по статусу квеста, лежит внутри `plugins/SmeltQuest/Quests/example.yml` (раздел «МЕНЮ DELUXEMENUS» внизу файла). Кнопка сдачи выполняет `[player] sq give true <id>`.

## 🏗️ Структура проекта

```
src/main/java/ru/smeltquest/
├── SmeltQuestPlugin.java          # точка входа, связывание сервисов
├── config/                        # ConfigManager, MessageManager
├── quest/                         # Quest, QuestType, QuestManager
├── progress/                      # ProgressManager (кэш + async-сохранение)
├── storage/                       # StorageService, SQLiteStorage, MySQLStorage
├── service/                       # BringService, RewardService, AntiAbuseService
├── listener/                      # 8 слушателей (7 типов + анти-абуз + коннект)
├── condition/                     # условия квестов: реестр, tool, world
├── module/                        # модули-аддоны (.yml): ModuleManager, условия, правила
├── command/                       # диспетчер /sq + 8 подкоманд
├── editor/                        # GUI-редактор (Manager, Listener, Holder)
├── placeholder/                   # расширение PlaceholderAPI
└── util/                          # ColorUtil (HEX), ItemBuilder

SmeltQuest-Addons/                 # примеры модулей-аддонов (.yml) + документация (попадают в .jar)
```

## 🔨 Сборка из исходников

```bash
git clone https://github.com/Feuvory/SmeltQuest.git
cd SmeltQuest
mvn clean package
# Готовый jar: target/SmeltQuest-1.1.0.jar
```

Папка `SmeltQuest-Addons/` упаковывается в .jar автоматически (из неё берутся примеры модулей).

## ⚙️ Типы заданий и цели

| Тип | `material` = | Пример |
|---|---|---|
| `PLANT` | блок культуры | `WHEAT`, `CARROTS`, `SUGAR_CANE` |
| `FISH` | предмет улова | `COD`, `ENCHANTED_BOOK` |
| `BRING` | предмет сдачи | `DIAMOND`, `WHEAT` |
| `BREAK` | блок добычи | `STONE`, `DIAMOND_ORE` |
| `KILL` | EntityType | `ZOMBIE`, `PLAYER` |
| `CRAFT` | результат крафта | `BREAD`, `DIAMOND_PICKAXE` |
| `EAT` | еда/напиток | `COOKED_BEEF`, `GOLDEN_APPLE` |

## 🗡️ Условие «чем»: tool

Поле `tool` требует определённый предмет в **основной руке** в момент действия (убийство, добыча, ловля и т.д.).

```yaml
# Убить 32 зомби железным мечом
type: KILL
material: ZOMBIE
amount: 32
tool: IRON_SWORD
```
```yaml
# Вскопать 32 камня железной киркой
type: BREAK
material: STONE
amount: 32
tool: IRON_PICKAXE
```

| Значение `tool` | Смысл |
|---|---|
| `IRON_SWORD` | один конкретный предмет |
| `[IRON_SWORD, DIAMOND_SWORD]` | любой из списка |
| `"*_SWORD"` | маска: любой меч (`IRON_*`, `*_PICKAXE` и т.п.) |
| `EMPTY` | голыми руками |
| `ANY` | любой предмет |

Остальные условия (`world`, `biome`, `time`, `weather`, `permission`, `y`, `sneaking`) задаются в разделе `conditions:`.
Ограничение по предмету можно выставить и в игре: `/sq editor` → слот справа от наград.

## 🧩 Аддоны (модули в .yml)

Модуль-аддон — обычный `.yml`-файл в папке `plugins/SmeltQuest/SmeltQuest-Addons/` (создаётся при первом запуске
вместе с примерами). Без программирования он умеет:

- **создавать свои именованные условия** — набор проверок (`tool`, `world`, `biome`, `time`, `weather`,
  `permission`, `y`, `sneaking`) под одним именем, режим `all`/`any`, подключается к квесту строкой `night-hunter: true`;
- **выполнять действия при выполнении квеста** — объявление, сообщение, предмет, опыт, деньги, любая команда.

```yaml
# SmeltQuest-Addons/my-module.yml
name: MyModule
conditions:
  night-hunter:
    match: all
    checks:
      time: NIGHT
      tool: "*_SWORD"
events:
  quest-complete:
    announce:
      quests: ["*"]
      actions:
        - "[broadcast] &#FFAA00&l» &f%player% &7выполнил квест %quest%&7!"
```

Полная документация со всеми форматами — в [`SmeltQuest-Addons/example.yml`](SmeltQuest-Addons/example.yml);
применить изменения: `/sq addons reload`, посмотреть загруженное: `/sq addons`.

## 📄 Лицензия

MIT — свободное использование и модификация с указанием авторства.
