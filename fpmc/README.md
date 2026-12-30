# FrontPole (`fpmc`) — читаемые исходники

Восстановленные из байткода и деобфусцированные исходники двух модулей FrontPole
для Minecraft 1.20.1 / Forge 47.x. Оба проекта собираются штатным ForgeGradle 6
с официальными маппингами Mojang (`official 1.20.1`).

```
source/
├── fpmc-content-loader/   загрузчик зашифрованных .fpm-модов (IModLocator)
└── fpmc-guard-hook/       guard-хук (сеть, auth-пакеты, direct-route, миксины)
```

## Сборка

Gradle Wrapper 8.14, Java 17 toolchain.

```bash
cd source/fpmc-content-loader && ./gradlew build
cd source/fpmc-guard-hook   && ./gradlew build
```

Артефакты:

- `source/fpmc-content-loader/build/libs/fpmc-content-loader-1.0.0.jar`
- `source/fpmc-guard-hook/build/libs/fpmc-guard-hook-1.0.0.jar`

`fpmc-guard-hook/libs/voicechat-forge-1.20.1-2.6.25.jar` подключён как
`compileOnly` — он нужен только для компиляции `VoiceConnectionMixin`
(`de.maxhenkel.voicechat.api.ClientVoicechatSocket`), в итоговый jar не входит.

## fpmc-content-loader

`com.frontlinemc.content` — 8 классов, оригинальные имена сохранены:

| Класс | Назначение |
|---|---|
| `ContentLocator` | `AbstractJarFileModLocator`: сканирует `<gameDir>/fpmods/*.fpm`, проверяет и отдаёт расшифрованные моды Forge |
| `ContentKeys` | приём AES-256 ключей от лаунчера через stdin (`FPMC_CONTENT_KEYS=stdin`, протокол `FPKEYS 1 <n>` / `<id> <base64>` / `END`) |
| `FpmHeader` | разбор заголовка `.fpm` (magic `FPMOD\r\n\x1a`, версия 1.1, размеры, nonce-префикс, keyId/modId/version/jarName, SHA-256 AAD) |
| `FpmFile` | AES-256-GCM по чанкам, параллельная проверка целостности, LRU-кэш 64 чанков |
| `FpmFileSystem` / `FpmPath` | read-only `FileSystem` (`fpm:`) поверх расшифрованного контейнера; `FileSystems.newFileSystem(fpmPath)` открывает его как zip |
| `MixinManifests` | инъекция `MixinConfigs`/`MixinConnector` из манифеста `.fpm`-мода в реестр `MainAttributes` Mixin |
| `ContentException` | ошибка формата/ключа/дешифрования |

Формат контейнера: заголовок + независимо зашифрованные чанки
(`chunkSize + 16` байт тега GCM), nonce = `noncePrefix(7) || chunkIndex(4) || lastChunkFlag(1)`.

## fpmc-guard-hook

Мод `fpmcguard` («FrontLine Core Engine»). Обфусцированные классы `a`, `a.a`,
`b.a`–`b.d` переименованы, строки (LCG-XOR) декодированы в читаемые литералы:

| Оригинал | Новый класс | Назначение |
|---|---|---|
| `com.frontlinemc.guard.hook.a` | `FpmcGuardHook` | `@Mod("fpmcguard")`: lifecycle-слушатели, проверка 11 известных читерских классов, вызов `GuardReport.sendAlertBlocking` (advisory) и `GuardAgent.notifyLoadComplete` |
| `a.a` | `net.DirectConnectRouter` | опциональный прямой маршрут мимо VPN по `FPMC_DIRECT_BIND` (TCP-проба, `Bootstrap.localAddress`, UDP-сокет голосового чата) |
| `b.a` | `network.AuthReplyPacket` | пакет клиент→сервер, payload до 4096 символов |
| `b.b` | `network.GuardNetwork` | канал `fpmcguard:auth`, регистрация пакетов |
| `b.c` | `network.AuthChallengePacket` | ответ на серверный nonce: через локальный ticket-broker (`ticket:nonce`) или session-token (`JVM_PROPERTY` / `ENV_VAR` / `FML_GAMEDIR_FILE` / `CWD_FILE`, затем `token:nonce`) |
| `b.d` | `network.TicketBrokerClient` | HTTP-клиент локального брокера (`FPMC_BROKER_URL` только `http://127.0.0.1:*`, `FPMC_BROKER_KEY`, `POST /ticket`, кэш 10 с, regex тикета `fpt1.*`) |

Миксины (`com.frontlinemc.guard.hook.mixin`) сохранены с теми же аннотациями:

- `ConnectionMixin` — `@Redirect` вызова `Bootstrap.connect(InetAddress,int)` внутри
  `Connection#connect(...)`; в аннотации намеренно оставлен SRG-литерал `m_290025_`
  (`remap = false`, runtime Forge 1.20.1 использует SRG-имена).
- `VoiceConnectionMixin` / `VoiceSocketMixin` — `@Pseudo`-миксины для voicechat:
  передают адрес сервера в `DirectConnectRouter` и подменяют `new DatagramSocket()`.

В исходниках SRG-идентификаторы `m_130072_` / `m_130136_` заменены на
`FriendlyByteBuf.writeUtf` / `readUtf` и при сборке автоматически реобфусцируются
обратно (проверено по `javap` собранного jar).

## Проверка

- Ресурсы (`mods.toml`, `fpmcguard.mixins.json`, `pack.mcmeta`,
  `META-INF/fpmc-ticket-v1`, service-файл локатора) перенесены из оригинальных jar без изменений.
- Сигнатуры классов и вызовы SRG в собранных jar сверены с оригиналом через `javap`.
- Русские строки и эмодзи в `.class` проверены по Modified UTF-8.
- Исходные jar и промежуточный анализ (CFR/Vineflower, декодер строк) лежат в
  `../_analysis/`.
