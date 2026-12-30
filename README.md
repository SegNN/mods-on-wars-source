# mods-on-wars-source

## Field Dynamics 1.0.0

[Проект и инструкция по сборке](mods_src/field-dynamics/README.md) · [Клиент и патч](https://github.com/SegNN/peniswaregovnoedsborka/releases/tag/field-dynamics-1.0.0)

Сборка для Minecraft 1.20.1 и Forge 47.4.28. Исходники общей механики находятся в `mods_src/field-dynamics`, изменения техники и эффектов — в `mods_src/ivf`, `mods_src/flpsvo` и `mods_src/shadedwar`. Для выпуска используются исходные JAR и файлы из [списка правок](mods_src/field-dynamics/patches.txt).

## Состав исходного снимка

Полные исходники модов сборки (без артефактов сборки `build/`, `.gradle/`, `_deps/`):

- `mcsrts/` — восстановленный Forge 1.20.1 мод (`0.1.0-beta`)
- `mods_src/` — 21 декомпилированный/восстановленный мод (`irondrone`, `fpautojoin`, `fpservers`, `fpcompat`, `fpfarsight`, `allah`, `ragdollifiedpc`, `ragdollifiedpr`, `taczadditions`, `tacz_mechanics`, `bodycam`, `bodycam_tacz`, `daffas_arsenal`, `endlessammo`, `maxstuff`, `qmp`, `saturn`, `voxy`) и 3 пропатченных open-source мода (`sound-physics-remastered-1.5.1-patched`, `AmbientSounds-6.3.12-fp`, `c2meF-0.2.0-alpha.12-fixed`)
- `mods_oss/` — 39 оригинальных open-source репозиториев точных версий из сборки
- `fpmc/` — только в локальном архиве (на GitHub не выгружается): исходники `fpmc-content-loader` и `fpmc-guard-hook`, а также 4 восстановленных `.fpm`-мода в `fpmc/source-mods/` (`flpsvo`, `fracturepoint`, `ivf`, `shadedwar`)

Подробная карта и результаты сборок — в [MODPACK_AUDIT.md](./MODPACK_AUDIT.md).
