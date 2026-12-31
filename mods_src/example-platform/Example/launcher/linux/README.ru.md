# ExampleLaucnher для Linux x86_64

## Flatpak — установка без привязки к дистрибутиву

На компьютере должен быть установлен Flatpak. Пакет использует окружение GNOME 51:
библиотеки GTK/WebKit и glibc берутся из него, а не из системы.
Нужны рабочий графический драйвер с OpenGL и доступ в интернет.

flatpak remote-add --user --if-not-exists flathub https://dl.flathub.org/repo/flathub.flatpakrepo
curl -fL --retry 3 https://31-77-120-180.sslip.io/ExampleLaucnher-x86_64.flatpak -o ExampleLaucnher.flatpak
flatpak install --user --or-update ./ExampleLaucnher.flatpak
flatpak run io.example.Launcher

После установки лаунчер появится в меню приложений.
Это собственный пакет Example, он не опубликован в каталоге Flathub.
Flathub используется для установки стандартного окружения GNOME.
Для обновления скачайте новый пакет и повторите flatpak install --user.

Java 17 и Forge 47.4.28 устанавливаются автоматически при первом запуске.
Данные Flatpak находятся в ~/.var/app/io.example.Launcher/data/Example.
У Flatpak отдельная папка игры: существующая установка AppImage не удаляется.
Файлы из «Загрузок» доступны для чтения; остальные файлы выбирайте через системные диалоги.
Для сохранения входа нужно разблокированное хранилище паролей рабочего стола
с поддержкой Secret Service. Войти без запоминания можно без него.
Сеть использует системную маршрутизацию, включая активный VPN.

## Альтернативные форматы

AppImage: https://31-77-120-180.sslip.io/ExampleLaucnher-x86_64.AppImage
Архив: https://31-77-120-180.sslip.io/ExampleLaucnher-linux-x86_64.tar.gz

В этих форматах GTK 3 и WebKitGTK 4.1 предоставляет система.
Для всей сборки, включая Axiom, нужна glibc 2.38+.
Распакуйте архив и запускайте ExampleLaucnher рядом с GameSetup.
Для AppImage: chmod +x ExampleLaucnher.AppImage
./ExampleLaucnher.AppImage --appimage-extract-and-run
Этот режим не требует FUSE.
Данные этих форматов находятся в ~/.local/share/Example
или в $XDG_DATA_HOME/Example, если XDG_DATA_HOME — абсолютный путь.
Не запускайте лаунчер от root.
