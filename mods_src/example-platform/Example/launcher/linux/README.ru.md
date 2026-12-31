# ExampleLaucnher для Linux x86_64

Распакуйте архив и запустите ExampleLaucnher из полученной папки.
Файл GameSetup должен оставаться рядом с ним.
Чтобы добавить ярлык в меню приложений, запустите bash install-desktop.sh.

Полная сборка поддерживает Ubuntu 24.04+ x86_64 (glibc 2.38+).
Axiom в сборке несовместим с Debian 12 из-за системной библиотеки glibc.
Установите зависимости:
sudo apt update
sudo apt install libgtk-3-0t64 libwebkit2gtk-4.1-0 libsecret-tools gnome-keyring xdg-utils

Один файл AppImage можно скачать и запустить:
curl -fL --retry 3 https://31-77-120-180.sslip.io/ExampleLaucnher-x86_64.AppImage -o ExampleLaucnher.AppImage
chmod +x ExampleLaucnher.AppImage
./ExampleLaucnher.AppImage --appimage-extract-and-run
Этот режим не требует FUSE. AppImage содержит лаунчер и установщик игры,
но GTK/WebKit и графические драйверы предоставляет система.

Для сохранения входа нужно разблокированное хранилище паролей GNOME Keyring или KWallet
с поддержкой Secret Service. Войти без запоминания можно без него.

Данные и игра находятся в ~/.local/share/Example.
При заданном абсолютном XDG_DATA_HOME используется $XDG_DATA_HOME/Example.
Java 17 и Forge 47.4.28 устанавливаются автоматически при первом запуске.
Не запускайте лаунчер от root.
Для Wayland при проблемах окна попробуйте GDK_BACKEND=x11 ./ExampleLaucnher.

Сетевая маршрутизация использует соединение системы. На Linux действует маршрут
вашего VPN, принудительный обход VPN из Windows-версии здесь не используется.
