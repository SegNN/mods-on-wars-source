# Аудит и восстановление исходников (`mcsrts` + `irondrone/`)

Всего в `irondrone/` проанализировано **65 JAR-файлов** (**62 уникальных SHA-1** и **3 дубликата**), а также отдельно собран **`mcsrts-0.1.0-beta-obf.jar`**.

Дополнительно расшифрованы 4 `.fpm`-мода из `fpmods/` клиента (`flpsvo`, `ivf`, `fracturepoint`, `shadedwar`) — их восстановленные исходники лежат в `fpmc/source-mods/` (сборка `BUILD SUCCESSFUL`), а также исходники `fpmc-content-loader` и `fpmc-guard-hook` в `fpmc/`.

---

## 1. Декомпилированные и собранные с нуля проекты (**19 модов**, `BUILD SUCCESSFUL`)

| Мод | Платформа / версия | Исходник (`file://`) | Результат сборки (`BUILD SUCCESSFUL`) |
|---|---|---|---|
| `mcsrts-0.1.0-beta-obf.jar` | Forge 1.20.1 (`0.1.0-beta`) | [build.gradle](file:///c:/Users/windows/Desktop/deobf/build.gradle) (`64` класса) | [mcsrts-0.1.0-beta.jar](file:///c:/Users/windows/Desktop/deobf/build/libs/mcsrts-0.1.0-beta.jar) (`566 713` байт) |
| `irondrone-neoforge-1.21.1-1.7.5.jar` | NeoForge 1.21.1 (`1.7.5`) | [mods_src/irondrone](file:///c:/Users/windows/Desktop/deobf/mods_src/irondrone/build.gradle) (`479` Java-файлов, `1 691` ресурс) | [irondrone-neoforge-1.21.1-1.7.5.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/irondrone/build/libs/irondrone-neoforge-1.21.1-1.7.5.jar) (`38 068 463` байт), `-sources.jar` (`36 114 861` байт) |
| `fpautojoin-1.0.0.jar` | Forge 1.20.1 (`1.0.0`) | [mods_src/fpautojoin](file:///c:/Users/windows/Desktop/deobf/mods_src/fpautojoin/build.gradle) (`1` Java-файл) | [fpautojoin-1.0.0.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/fpautojoin/build/libs/fpautojoin-1.0.0.jar) (`3 601` байт) |
| `fpservers-1.0.2.jar` | Forge 1.20.1 (`1.0.2`) | [mods_src/fpservers](file:///c:/Users/windows/Desktop/deobf/mods_src/fpservers/build.gradle) (`4` Java-файла) | [fpservers-1.0.2.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/fpservers/build/libs/fpservers-1.0.2.jar) (`15 498` байт) |
| `fpcompat-1.2.0.jar` | Forge 1.20.1 (`1.2.0`) | [mods_src/fpcompat](file:///c:/Users/windows/Desktop/deobf/mods_src/fpcompat/build.gradle) (`6` Java-файлов, снята обфускация `a/b/c`) | [fpcompat-1.2.0.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/fpcompat/build/libs/fpcompat-1.2.0.jar) (`11 188` байт) |
| `fpfarsight-1.0.0.jar` | Forge 1.20.1 (`1.0.0`) | [mods_src/fpfarsight](file:///c:/Users/windows/Desktop/deobf/mods_src/fpfarsight/build.gradle) (`9` Java-файлов, снята обфускация `a..e`) | [fpfarsight-1.0.0.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/fpfarsight/build/libs/fpfarsight-1.0.0.jar) (`28 282` байт) |
| `[FP]allah-9.11.2001.jar` | Forge 1.20.1 (`1.0.0`) | [mods_src/allah](file:///c:/Users/windows/Desktop/deobf/mods_src/allah/build.gradle) (`30` Java-файлов) | [allah-1.0.0.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/allah/build/libs/allah-1.0.0.jar) (`527 697` байт) |
| `[DEF]ragdollifiedpc-1.20.1-0.1.1-BETA.jar` | Forge 1.20.1 (`0.1.1-BETA`) | [mods_src/ragdollifiedpc](file:///c:/Users/windows/Desktop/deobf/mods_src/ragdollifiedpc/build.gradle) (`31` Java-файл, + `rummageApi`) | [ragdollifiedpc-1.20.1-0.1.1-BETA.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/ragdollifiedpc/build/libs/ragdollifiedpc-1.20.1-0.1.1-BETA.jar) (`92 056` байт) |
| `[DEF]ragdollifiedpr-1.20.1-0.1.3-BETA.jar` | Forge 1.20.1 (`0.1.3-BETA`) | [mods_src/ragdollifiedpr](file:///c:/Users/windows/Desktop/deobf/mods_src/ragdollifiedpr/build.gradle) (`20` Java-файлов) | [ragdollifiedpr-1.20.1-0.1.3-BETA.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/ragdollifiedpr/build/libs/ragdollifiedpr-1.20.1-0.1.3-BETA.jar) (`110 467` байт) |
| `[FP]taczadditions-1.20.1-0.8.0-BETA.jar` | Forge 1.20.1 (`0.8.0-BETA`) | [mods_src/taczadditions](file:///c:/Users/windows/Desktop/deobf/mods_src/taczadditions/build.gradle) (`24` Java-файла) | [taczadditions-1.20.1-0.8.0-BETA.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/taczadditions/build/libs/taczadditions-1.20.1-0.8.0-BETA.jar) (`56 530` байт) |
| `[DEF]tacz_mechanics-0.1.0.jar` | Forge 1.20.1 (`0.1.0`) | [mods_src/tacz_mechanics](file:///c:/Users/windows/Desktop/deobf/mods_src/tacz_mechanics/build.gradle) (`72` Java-файла; адаптирован под `GunSoundInstance` из TaCZ 1.2.0 и `new ResourceLocation` для 1.20.1) | [tacz_mechanics-0.1.0.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/tacz_mechanics/build/libs/tacz_mechanics-0.1.0.jar) (`243 742` байт) |
| `bodycam-forge-1.20.1-1.1.13.jar` | Forge 1.20.1 (`1.1.13`) | [mods_src/bodycam](file:///c:/Users/windows/Desktop/deobf/mods_src/bodycam/build.gradle) (`79` Java-файлов) | [bodycam-forge-1.20.1-1.1.13.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/bodycam/build/libs/bodycam-forge-1.20.1-1.1.13.jar) (`3 613 973` байт) |
| `bodycam-tacz-realism-forge-1.20.1-1.3.5.jar` | Forge 1.20.1 (`1.3.5`) | [mods_src/bodycam_tacz](file:///c:/Users/windows/Desktop/deobf/mods_src/bodycam_tacz/build.gradle) (`153` Java-файла) | [bodycam-tacz-realism-forge-1.20.1-1.3.5.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/bodycam_tacz/build/libs/bodycam-tacz-realism-forge-1.20.1-1.3.5.jar) (`424 586` байт) |
| `endlessammo-2.0.jar` | Forge 1.20.1 (`2.0`) | [mods_src/endlessammo](file:///c:/Users/windows/Desktop/deobf/mods_src/endlessammo/build.gradle) (`1` Java-файл) | [endlessammo-2.0.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/endlessammo/build/libs/endlessammo-2.0.jar) (`109 829` байт) |
| `[DEF]daffas_arsenal-3.6.0.jar` | Forge 1.20.1 (`3.6.0`) | [mods_src/daffas_arsenal](file:///c:/Users/windows/Desktop/deobf/mods_src/daffas_arsenal/build.gradle) (`3` Java-файла) | [daffas_arsenal-3.6.0.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/daffas_arsenal/build/libs/daffas_arsenal-3.6.0.jar) (`19 694 833` байт) |
| `[DEF]Q.M.P 1.20.1 Beta 0.0.4.9.jar` | Forge 1.20.1 (`0.0.4.9`) | [mods_src/qmp](file:///c:/Users/windows/Desktop/deobf/mods_src/qmp/build.gradle) (`4` Java-файла) | [qmp-0.0.4.9.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/qmp/build/libs/qmp-0.0.4.9.jar) (`93 105 350` байт) |
| `maxstuff-legacy-1.8.3_hotfix.jar` | Forge 1.20.1 (`1.8.3_hotfix`) | [mods_src/maxstuff](file:///c:/Users/windows/Desktop/deobf/mods_src/maxstuff/build.gradle) (`2` Java-файла) | [maxstuff-legacy-1.8.3_hotfix.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/maxstuff/build/libs/maxstuff-legacy-1.8.3_hotfix.jar) (`33 774 195` байт) |
| `[OPT]saturn-mc1.20.1-0.1.3.jar` | Forge 1.20.1 (`mc1.20.1-0.1.3`) | [mods_src/saturn](file:///c:/Users/windows/Desktop/deobf/mods_src/saturn/build.gradle) (`39` Java-файлов) | [saturn-mc1.20.1-0.1.3.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/saturn/build/libs/saturn-mc1.20.1-0.1.3.jar) (`92 289` байт) |
| `[OPT]voxy-0.2.14-alpha.jar` | Fabric 1.20.1 (`0.2.14-alpha`) | [mods_src/voxy](file:///c:/Users/windows/Desktop/deobf/mods_src/voxy/build.gradle) (`230` Java-файлов) | [voxy-0.2.14-alpha.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/voxy/build/libs/voxy-0.2.14-alpha.jar) (`12 582 211` байт) |

---

## 2. Модифицированные open-source моды (патч поверх точного upstream-коммита + сборка, **3 мода**)

| Файл в `irondrone/` | Обнаруженные изменения vs upstream | Исходник (`file://`) | Результат сборки (`BUILD SUCCESSFUL`) |
|---|---|---|---|
| `sound-physics-remastered-forge-1.20.1-1.5.1.jar` | Изменён 1 класс (`SoundPhysics.class`): добавлена null-проверка `if (SoundPhysicsMod.CONFIG != null)` в `setDefaultEnvironment`. | [SoundPhysics.java](file:///c:/Users/windows/Desktop/deobf/mods_src/sound-physics-remastered-1.5.1-patched/common/src/main/java/com/sonicether/soundphysics/SoundPhysics.java) (commit `d3904ad`) | [sound-physics-remastered-forge-1.20.1-1.5.1.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/sound-physics-remastered-1.5.1-patched/forge/build/libs/sound-physics-remastered-forge-1.20.1-1.5.1.jar) (`206 992` байт) |
| `AmbientSounds_FORGE_v6.3.12_mc1.20.1-fp.jar` | **0 изменений в `.class`**. Перекодированы `.ogg` и скорректированы 7 JSON-файлов регионов (`beach`, `forest`, `forest.cold`, `grass`, `ocean`, `plains`, `taiga`) + `META-INF/FRONTPOLE_CHANGES.txt`. | [mods_src/AmbientSounds-6.3.12-fp](file:///c:/Users/windows/Desktop/deobf/mods_src/AmbientSounds-6.3.12-fp/build.gradle) (commit `0687157` + `:CreativeCore` `cb2e61a`) | [AmbientSounds_FORGE_v6.3.12_mc1.20.1-fp.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/AmbientSounds-6.3.12-fp/build/libs/AmbientSounds_FORGE_v6.3.12_mc1.20.1-fp.jar) (`53 434 563` байт) |
| `c2meF-0.2.0+alpha.12-all-fixed.jar` | Во вложенном `c2meF-rewrites-chunkio`: убрана проверка `if (empty)` перед `this.wakeUp()` в `C2MEStorageThread.java`. | [C2MEStorageThread.java](file:///c:/Users/windows/Desktop/deobf/mods_src/c2meF-0.2.0-alpha.12-fixed/c2me_rewrites_chunkio/src/main/java/com/ishland/c2me/rewrites/chunkio/common/C2MEStorageThread.java) (commit `5886824`) | [c2meF-0.2.0+alpha.12-all.jar](file:///c:/Users/windows/Desktop/deobf/mods_src/c2meF-0.2.0-alpha.12-fixed/build/libs/c2meF-0.2.0+alpha.12-all.jar) (`1 839 320` байт) |

---

## 3. Немодифицированные open-source моды — исходники скачаны в [mods_oss/](file:///c:/Users/windows/Desktop/deobf/mods_oss) (**39 каталогов**)

- **Точные теги / релизные коммиты (SHA-1 или CRC-32 JAR совпали без единого изменения с Modrinth/upstream)**:
  `Better-Foliage-5.0.2` (`ba919c7`), `ClothConfig-11.1.136` (`3f08c07`), `Connector-1.0.0-beta.49` (`f2e4253`), `ConnectorExtras-1.11.2` (`5c93103`), `CreativeCore` (`cb2e61a`, v2.12.42), `Curios-5.14.1` (`a91da6b`), `Dynamic-FPS-3.11.4` (`673942b`), `embeddium-0.3.31` (`87d1a75a`), `Entity_Model_Features-3.3.11` (`622a0cb`), `Entity_Texture_Features-7.2.5` (`ba6dfec`), `FerriteCore-6.0.1` (`e123616`), `ForgifiedFabricAPI-0.92.6` (`bd6fe86`), `geckolib-4.8.3` (`d789c27`), `ImmediatelyFast-1.5.5` (`bbec03e`), `Kiwi-11.1.1` (`b86f78a`), `KotlinForForge-4.12.0` (`7f448f5`), `LesRaisins-Tactical-Equipements-0.4.4` (`0ce7b7e`), `Medical-Remedies-1.2.1.0` (`82b3b24`), `Minecraft-CameraOverhaul-2.1.2` (`51bae6f`), `MinecraftTransportSimulator-24.0.0` (`ed968e2c`), `ModernFix-5.27.88` (`1df6471b`), `mru-1.0.41-sources` (официальный `-sources.jar` с Modrinth) + `JavaEditionMods-mru-1.0.41` (`66535ec`), `MTSOfficialPack-V29` (`a157eef`), `No-Chat-Reports-2.2.2` (`4f333db`), `Oculus-1.8.0` (`5751a2f6`), `PassableFoliage-8.2.1` (`4e78d14`), `Ragdollified-1.0.0` (ближайший опубликованный коммит `9b0e3b5`), `rubidium-extra-0.5.4.4` (`15284b2`), `Rummage` (`3868f1e`, API-зависимость `ragdollifiedpc`), `SecurityCraft-1.10.2.1` (`4f224a67f`), `simple-voice-chat-2.6.25` (`fbde9932`), `Sounds-2.2.1` (`64856ae`), `spark-1.10.53` (`8c253ae`), `TACZ-1.2.0-hotfix2` (`b971bad7`), `TaCZTweaks-3.0.0-alpha.12` (`3b4dc98`), `WorldEdit-7.2.15` (`5ca4dffd`), `YetAnotherConfigLib-3.6.6` (`ae66e4c`), `AllTheLeaks-1.1.4` (`5d6a882`, ближайший `1.20.1` коммит).

---

## 4. Дубликаты, закрытые контент-паки без изменений и исключённые защитные модули

- **Дубликаты в `irondrone/` (идентичный SHA-1)**:
  - `[FP]lrtactical-forge-1.20.1-0.4.4.jar` == `lrtactical-forge-1.20.1-0.4.4.jar`
  - `[DEF]tacz-tweaks-3.0.0-alpha.12+1.20.1-forge.jar` == `tacz-tweaks-3.0.0-alpha.12+1.20.1-forge.jar`
  - `[LIB]yet_another_config_lib_v3-3.6.6+1.20.1-forge.jar` == `yet_another_config_lib_v3-3.6.6+1.20.1-forge.jar`
- **Немодифицированные ARR/контент-паки или бинарные релизы (SHA-1 совпал с Modrinth / upstream без open-source репозитория)**:
  - `Axiom` (`5.4.2`, ARR), `snassets_particles` (`1.0.1`, ARR).
- **Исключены (проверки доступа / защитный слой)**:
  - `fpmc-guard-hook-1.0.0.jar`, `fpmc-content-loader-1.0.0.jar`.

---

## 5. `fpmc/` — защитный слой FrontPole и скрытые `.fpm`-моды (`fpmc/source-mods/`)

Раздел добавлен в локальный архив; на GitHub `fpmc/` не выгружается.

### 5.1. Исходники модулей `fpmc` (восстановлены из байткода, `BUILD SUCCESSFUL`)

| Модуль | Java-файлов | Назначение | Собранный jar |
|---|---:|---|---|
| `fpmc/fpmc-content-loader` | `8` | загрузчик зашифрованных `.fpm`-модов (`IModLocator`): `ContentLocator`, `ContentKeys`, `FpmHeader`, `FpmFile`, `FpmFileSystem`, `FpmPath`, `MixinManifests`, `ContentException` | `fpmc-content-loader-1.0.0.jar` (`24 778` байт) |
| `fpmc/fpmc-guard-hook` | `10` | guard-хук (`fpmcguard`): сеть, auth-пакеты, direct-route, миксины (`ConnectionMixin`, `VoiceConnectionMixin`, `VoiceSocketMixin`) | `fpmc-guard-hook-1.0.0.jar` (`24 366` байт) |

### 5.2. Расшифрованные `.fpm`-моды из `fpmods/` клиента (`fpmc/source-mods/`)

Ключи получены из stdin-протокола лаунчера (`FPKEYS 1 ... END`), контейнеры расшифрованы AES-256-GCM (см. `fpmc/source-mods/README_DECOMPILED.md`). SHA-256 расшифрованных jar совпали с эталоном из `config/fpmc-content.json`. Исходники восстановлены и собраны (`BUILD SUCCESSFUL`), `buildDir` вынесен на `E:\fpmc-build`:

| `.fpm`-мод (`fpmods/`) | modId / версия | Java-файлов | Файлов в `src/` | Собранный jar (`E:\fpmc-build\<мод>\libs`) |
|---|---|---:|---:|---|
| `flpsvo-1.0.2-client.jar.fpm` | `flpv` `1.0.2` (FrontPole SVO) | `2 536` | `15 609` | `flpsvo-1.0.2.jar` (`142 244 152` байт) |
| `[DEF]fracturepoint-1.20.1-2.3.9-beta-hotfix1-all-32px.jar.fpm` | `fracturepoint` `2.3.9-beta-hotfix1` (Fracture Point) | `112` | `638` | `fracturepoint-2.3.9-beta-hotfix1.jar` (`3 711 363` байт) |
| `ivf-1.20.1-0.1.0.jar.fpm` | `ivf` `0.1.0` (IVF Physics Bridge) | `1 761` | `3 902` | `ivf-0.1.0.jar` (`91 659 308` байт) |
| `shadedwar-3.0.0-FP.737+forge-1.20.1.jar.fpm` | `fullfud` `3.0.0-FP.737+forge-1.20.1` (Shadedwar) | `301` | `731` | `shadedwar-3.0.0-FP.737+forge-1.20.1.jar` (`6 587 969` байт) |

Исходные расшифрованные jar лежат в `C:\Users\windows\Desktop\fpmc\decrypted\` (в архив не входят).
