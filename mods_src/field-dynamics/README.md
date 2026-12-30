# Field Dynamics 1.0.0

Minecraft Java 1.20.1 · Forge 47.4.28 · JDK 17

[Готовый клиент, патч и инструкция](https://github.com/SegNN/peniswaregovnoedsborka/releases/tag/field-dynamics-1.0.0)

В выпуск входят четыре JAR. Field Dynamics отвечает за травмы, помощь, отдачу TaCZ, повреждения машин и эвакуацию. В IVF изменены подвеска, гусеницы, затухание колебаний после удара и буксировка. FLPV и Shadedwar обрабатывают игровые события, вспышки, пыль, осколки и дым.

## Где менять код

| Каталог | Содержимое |
| --- | --- |
| [src/main](src/main) | Основной мод, сетевое состояние, рецепты и ресурсы |
| [../ivf](../ivf), [../flpsvo](../flpsvo), [../shadedwar](../shadedwar) | Изменённые классы и шейдеры в исходных проектах |
| [src/test](src/test) | Проверки расчётов, контактов и совместимости |
| [smoke](smoke) | Сценарии для изолированного клиента |

Задача `stagePatches` читает [patches.txt](patches.txt) и копирует 48 файлов из соседних проектов в `build/generated/field-patches`. Включённые шейдеры из `src/main/java/assets` попадают в ресурсы. Для добавления ещё одного изменённого класса соседнего мода внесите его путь в список. Правки в `build` пропадут при следующей сборке.

## Как воспроизвести выпуск

Понадобятся JDK 17 x64, Python 3.11 или новее и Git с Git LFS. Для первой сборки нужен доступ к репозиториям Gradle и Forge. На Windows удобен короткий рабочий путь, например `D:\MC`.

Выполните из корня этого репозитория в PowerShell. Команда `clone` нужна один раз. Если рядом уже лежит клон сборки, укажите его путь при запуске `prepare.py`.

```powershell
git -c core.longpaths=true clone --filter=blob:none --no-checkout https://github.com/SegNN/peniswaregovnoedsborka.git ../field-pack
Set-Location mods_src/field-dynamics
python prepare.py --pack-repo ../../../field-pack
.\gradlew.bat check jar
python assemble.py --verify-release
```

В Linux и macOS используйте `./gradlew` и `python3`. Если уже есть полная папка модов **до установки патча**, вместо клонирования и команды с `--pack-repo` можно выполнить `python prepare.py --mods "D:\MC\original\mods"`.

Скрипт подготовки проверяет 15 файлов по [compile-list.txt](compile-list.txt). В режиме Git он берёт оригиналы из снимка `d6d1907`, а отсутствующие зависимости из `3592150`. Для FLPV нужен Git LFS. В папке `compilemods` остаются проверенные копии. Профиль игры при этом не меняется.

`check` запускает `verifyPhysics`, после `jar` автоматически выполняется `reobfJar`. Скрипт `assemble.py` распределяет классы и ресурсы между тремя исходными JAR и новым модом. Для игры нужны **все четыре файла из `dist/mods`**. Список записей доступен в `dist/changes.json`.

Параметр `--verify-release` сверяет результат с [release.sha256](release.sha256). Для новой версии после собственных правок запускайте `python assemble.py` без этого параметра. Для побайтного сравнения использовались Temurin 17.0.21.1, Gradle 8.14.3 и Python 3.14. На других версиях компилятора или библиотеки сжатия байты могут отличаться.

## Как повторить игровые испытания

Стендовая сборка предназначена для отдельного пустого профиля. Она создаёт или открывает мир `Bench`, двигает технику, ставит блоки и закрывает клиент после прогона. Сохраните рабочие миры отдельно.

```powershell
.\gradlew.bat jar -Pbench
python assemble.py --bench --out dist-bench/mods
```

В тестовом профиле замените четыре мода файлами из `dist-bench/mods` и добавьте аргумент Java `-Dfield.test=true`. Базовый прогон проверяет технику, травмы, помощь, оружие, эффекты и эвакуацию. Для отдельного сценария добавьте одну строку из таблицы.

| Аргументы Java | Сценарий |
| --- | --- |
| `-Dfield.load=true -Dfield.crew=true` | Колонна из 2, 4, 8, 12 и 16 БМП с имитацией занятых мест, затем восстановление на 3 машинах |
| `-Dfield.climb=true` | Правый борт на плите и блоке |
| `-Dfield.climb=true -Dfield.left=true` | Левый борт на тех же препятствиях |
| `-Dfield.waves=true` | Импульсы, детонации и просадка угла машины |
| `-Dfield.towtest=true` | Буксировка БМП до мастерской |
| `-Dfield.stage=true` | Эффекты на разных ракурсах |

События отмечены словом `BENCH` в `logs/latest.log`. Отдельные сценарии записывают CSV в папку клиента. Измерения на встроенном сервере с имитацией экипажей не показывают полную нагрузку выделенного сервера с игроками. Перед возвращением к обычной игре выполните сборку без `-Pbench` и `--bench`.

Адаптированные части [player-voxel-damage](https://github.com/Chelovechic/player-voxel-damage) сопровождаются [лицензией MIT](src/main/resources/LICENSE-player-voxel-damage.txt).
