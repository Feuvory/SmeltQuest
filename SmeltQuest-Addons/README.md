# 🧩 SmeltQuest-Addons

Модули-аддоны SmeltQuest — обычные `.yml`-файлы. Программировать ничего не нужно.

На сервере папка лежит здесь: `plugins/SmeltQuest/SmeltQuest-Addons/`
(создаётся при первом запуске вместе с примерами из этой папки).

| Файл | Что внутри | По умолчанию |
|---|---|---|
| [`example.yml`](example.yml) | **Полная документация** по формату модулей + примеры | выключен |
| [`conditions-pack.yml`](conditions-pack.yml) | Готовые условия: `night-hunter`, `deep-miner`, `desert-night`, `vip-only` | включён |
| [`broadcast.yml`](broadcast.yml) | Объявление в чат о выполненных квестах | выключен |

## Что умеет модуль

1. **Свои условия для квестов** (`conditions:`) — именованные наборы проверок
   (`tool`, `world`, `biome`, `time`, `weather`, `permission`, `y`, `sneaking`),
   которые подключаются к квесту одной строкой.
2. **Действия на события** (`events:`) — когда игрок выполнил квест: сообщение, объявление,
   предмет, опыт, деньги, любая консольная команда.

## Быстрый старт

1. Откройте `conditions-pack.yml` или скопируйте `example.yml` и поменяйте `name:`
2. В квесте добавьте условие модуля:
   ```yaml
   type: KILL
   material: ZOMBIE
   amount: 16
   conditions:
     night-hunter: true
   ```
3. Выполните `/sq addons reload`, проверьте `/sq addons` и `/sq list`

Подробности и все форматы значений — в [`example.yml`](example.yml).
