# Линотип / Linotype

Java-ориентированный движок веб-приложений Астроники. Версия 0.5.0 Alpha.

## Сборка

JDK 27, Gradle Wrapper.

```bash
bash ./gradlew check :example:generateSite :example:generateModelDemo :cli:installDist
bash ./gradlew :core:publishToMavenLocal :linotype:publishToMavenLocal
```

Java-авторинг: `example/src/main/java/ru/astronika/example/ModelDemo.java` создаёт независимую модель на Java. Экспортёр генерирует веб-файлы. Старый API Website и Element сохранён. Клиентский компилятор пока поддерживает ограниченное подмножество Java.

CLI (Linux; в Windows используйте linotype.bat):

```bash
cli/build/install/linotype/bin/linotype init demo --name Demo
cli/build/install/linotype/bin/linotype check demo/project.json
cli/build/install/linotype/bin/linotype build demo/project.json -o demo/dist
cli/build/install/linotype/bin/linotype preview demo/dist
```

JSON — версия 1 формата модели для будущей Студии, не обязательный язык авторинга. `build` требует новый или пустой каталог вывода; `preview` обслуживает только готовый каталог на 127.0.0.1, без автоматической пересборки. Компиляция — source-js, дополнительные доверенные бэкенды подключаются через ServiceLoader.

Модули: core (модель и JSON), linotype (веб-экспорт, компилятор и существующий API), cli (CLI и preview), example. Maven: ru.astronika:linotype-core и ru.astronika:linotype версии 0.5.0-alpha.

Лицензия движка ещё не утверждена. TeaVM, WASM, 2D/3D-сцены и Студия — дальнейшая работа.

## Проверки совместимости

Отдельный workflow Linotype compatibility проверяет два демонстрационных сайта в Chromium, Firefox и WebKit через Playwright Java. Для локального запуска:

```bash
bash ./gradlew -PbrowserChecks=true :browser-checks:installBrowsers
bash ./gradlew -PbrowserChecks=true :browser-checks:run
```

Эксперимент TeaVM 0.17.0 расположен в experiments/teavm. Отдельно проверяется байткод Java 21 и Java 27, коллекции, records и lambda. Он не подключается к обычной сборке или экспортёру. Успех эксперимента не означает поддержку всей стандартной библиотеки Java и не является интеграцией TeaVM в API Линотипа.

## Java-проекты в CLI

```bash
cli/build/install/linotype/bin/linotype init demo-java --java
cli/build/install/linotype/bin/linotype check demo-java/Project.java --trusted-java
cli/build/install/linotype/bin/linotype build demo-java/Project.java --trusted-java -o demo-java/dist
```

Флаг `--trusted-java` разрешает компиляцию и выполнение локального Java-класса с методом `public static ProjectModel project()`. Это обычный доверенный код JVM, не песочница. Не применять к непроверенным проектам.
