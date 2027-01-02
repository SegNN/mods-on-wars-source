# Автовосстановление сайта Example

На ВДС установлены /opt/example/maintenance/ensure_web.py и таймер example-web-ensure.timer.
Проверка запускается через 45 секунд после старта системы и затем примерно раз в минуту.

Скрипт запускает только example-web, если контейнер остановлен. После трёх последовательных ошибок внутреннего HTTP-запроса контейнер перезапускается. Для него также действует Docker restart policy unless-stopped.

Для HTTPS проверяется адрес 31-77-120-180.sslip.io через локальный порт 443 с обычной проверкой сертификата. Служебный JSON именно этого сертификата сохраняется в /opt/example/maintenance/example-certificate-metadata.json. При повреждении JSON скрипт восстанавливает его из этой исправной копии и перечитывает прежнюю конфигурацию Caddy. Закрытый ключ, сам сертификат, порты и настройки маршрутов скрипт не изменяет.

Состояние проверяется через systemctl status example-web-ensure.timer и journalctl -u example-web-ensure.service.
Для планового отключения сайта сначала остановите таймер через systemctl stop example-web-ensure.timer. После обслуживания включите его через systemctl start example-web-ensure.timer.
