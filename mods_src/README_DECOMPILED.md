# Расшифрованные `.fpm` и декомпилированные исходники

## Происхождение

Ключи (`FPKEYS 1 4 ... END`) получены из stdin-протокола лаунчера при запуске игры
(`_analysis/capture/stdin_javaw.exe_20261229_195840_859.bin`) и использованы для
AES-256-GCM расшифровки контейнеров по формату `FpmFile` (чанки 65536 байт,
nonce = `noncePrefix(7) || chunkIndex(4) || lastChunkFlag(1)`, AAD = SHA-256 заголовка).

Расшифрованы **актуальные версии** из
`%APPDATA%/FrontPoleLauncher/client/privatkaigilconflict-free/fpmods`:

| Файл `.fpm` | SHA-256 расшифрованного jar | Размер | Классов | Java-файлов | Исходник |
|---|---|---:|---:|---:|---|
| `[DEF]fracturepoint-1.20.1-2.3.9-beta-hotfix1-all-32px.jar.fpm` | `6fc4efde44316818bd85238dbe55ef8884136c54c0b9420c2a63cf2665932fd7` | 3 699 683 | 137 | 112 | `source-mods/fracturepoint/` |
| `flpsvo-1.0.2-client.jar.fpm` | `da82d65ed0b307056f523c8a846b2890d6a2a8ce5e9d7336c65d7bd4c4b416f2` | 140 263 352 | 4 880 | 2 537 | `source-mods/flpsvo/` |
| `ivf-1.20.1-0.1.0.jar.fpm` | `3bfa1371926846c8b706502a02ce3f19af536ef2a3325019b589c2adba09d4f3` | 91 302 128 | 3 179 | 1 761 | `source-mods/ivf/` |
| `shadedwar-3.0.0-FP.737+forge-1.20.1.jar.fpm` | `55ee2fb0c32399487afd3255e59b06edf97111683424a0edf281ba5e5f0ce7b9` | 6 588 629 | 460 | 301 | `source-mods/shadedwar/` |

SHA-256 всех четырёх jar совпали с эталонными значениями из
`config/fpmc-content.json` — расшифровка/целостность подтверждены.

Сами расшифрованные jar лежат в `C:\Users\windows\Desktop\fpmc\decrypted\` (в архив не входят).

## Метаданные модов

| Каталог | modId | Версия | Название |
|---|---|---|---|
| `fracturepoint` | `fracturepoint` | `2.3.9-beta-hotfix1` | Fracture Point |
| `flpsvo` | `flpv` | `1.0.2` | FrontPole SVO |
| `ivf` | `ivf` | `0.1.0` | IVF Physics Bridge |
| `shadedwar` | `fullfud` | `3.0.0-FP.737+forge-1.20.1` | Shadedwar |

## Про старые копии на десктопе

Файлы `flpsvo-1.0.2-client.jar.fpm` и `ivf-1.20.1-0.1.0.jar.fpm` в корне `Desktop/fpmc`
— старые версии с другими keyId (`flpv-cb4f07c32906`, `ivf-7a73b67b67b2`). Текущий
лаунчер отдаёт ключи только для обновлённых файлов (`flpv-85e99a12c17c`,
`ivf-c1c0c70551b3`), поэтому старые копии этими ключами не открываются. Актуальные
версии (из `fpmods`) расшифрованы и лежат в `decrypted/`.
