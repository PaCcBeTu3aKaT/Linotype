# Линотип / Linotype

Java-ориентированный движок веб-приложений Астроники. Версия 0.6.2 Alpha.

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

Модули: core (модель и JSON), linotype (веб-экспорт, компилятор и существующий API), cli (CLI и preview), example. Maven: ru.astronika:linotype-core и ru.astronika:linotype версии 0.6.2-alpha.

Лицензия движка ещё не утверждена. WASM, 2D/3D-сцены и Студия — дальнейшая работа.

## Проверки совместимости

Основной CI проверяет сгенерированный счётчик через Playwright Java в Chromium (пять и шесть нажатий, сброс и оба состояния переключателя). Для локального запуска:

```bash
bash ./gradlew -PbrowserChecks=true :browser-checks:installChromium
bash ./gradlew -PbrowserChecks=true :browser-checks:counterCheck
```

Отдельный workflow Linotype compatibility проверяет демонстрационные сайты и живой предпросмотр в Chromium, Firefox и WebKit через Playwright Java. Для локального запуска:

```bash
bash ./gradlew -PbrowserChecks=true :browser-checks:installBrowsers
bash ./gradlew -PbrowserChecks=true :browser-checks:run
```

Эксперимент TeaVM 0.17.0 расположен в experiments/teavm. Отдельно проверяется байткод Java 21 и Java 27, коллекции, records и lambda. Сам эксперимент не подключается к обычной сборке; рабочая интеграция TeaVM описана ниже. Успех эксперимента не означает поддержку всей стандартной библиотеки Java и не является интеграцией TeaVM в API Линотипа.

## Java-проекты в CLI

```bash
cli/build/install/linotype/bin/linotype init demo-java --java
cli/build/install/linotype/bin/linotype check demo-java/Project.java --trusted-java
cli/build/install/linotype/bin/linotype build demo-java/Project.java --trusted-java -o demo-java/dist
```

Флаг `--trusted-java` разрешает компиляцию и выполнение локального Java-класса с методом `public static ProjectModel project()`. Это обычный доверенный код JVM, не песочница. Не применять к непроверенным проектам.

## Компилятор TeaVM (0.5.1 Alpha)

Отдельный модуль `teavm` подключает TeaVM 0.17.0 через ClientBackend и ServiceLoader. В CLI он доступен по умолчанию:

```bash
linotype build Project.java --trusted-java --backend teavm -o dist
bash ./gradlew :example:generateTeaVmDemo
```

Java-проект должен указывать отдельный Java-файл клиентской логики. В нём публичные статические методы void без аргументов связываются с обработчиками. Разрешены обычные классы, records, коллекции, lambda и вспомогательные методы в пределах поддерживаемых TeaVM библиотек. Пакеты поддерживаются, исходный вход пока один файл. Browser.text, setTheme, restoreTheme, setPreference и restorePreference доступны через TeaVM bridge. Литеральные DOM ID проверяются экспортёром, динамические ID проверяются в браузере. Специальные enableDiagram, enablePageMotion и enableMailForm остаются в source-js и отклоняются в TeaVM. Неподдерживаемые возможности библиотеки Java могут завершить сборку ошибкой. WASM пока не экспортируется.

Для лёгкого CLI без зависимостей TeaVM: `bash ./gradlew -Plightweight=true :cli:installDist`. Старый компилятор source-js остаётся по умолчанию. Java-логика не исполняется на JVM при компиляции клиентского кода; Java-провайдер модели по-прежнему требует явного доверия. Компилятор не является песочницей.

Java-пример: `example/src/main/java/ru/astronika/example/AdvancedClient.java`, выход `example/build/teavm-site/`. Maven-артефакт: `ru.astronika:linotype-teavm:0.6.2-alpha`.

## Модель интерфейса (0.5.2 Alpha)

Добавлены GRID, STACK, LIST и LIST_ITEM, неизменяемые NodeStyle и адаптивные варианты PHONE (до 600 px) и TABLET (до 900 px). Свойства модели типизированы перечнем допустимых значений, не содержат готового CSS. Экспортёр повторно использует классы одинаковых наборов оформления. Старые JSON-проекты схемы 1 загружаются с пустыми стилями; новые поля расширяют схему аддитивно (старые движки могут их отклонить). Пример ModelDemo показывает адаптивную сетку. Темы, реактивность и полноценный редактор — дальнейшая работа.

## Режим разработки (0.5.3 Alpha)

```bash
linotype dev demo/Project.java --trusted-java
linotype dev demo/Project.java --trusted-java --backend teavm --port 8080
linotype dev demo/project.json
```

Команда печатает адрес локального сервера. Откройте его в браузере и редактируйте проект. Каждые 500 мс проверяются метаданные обычных файлов каталога проекта и его подкаталогов. Скрытые каталоги и файлы, symlinks, build, dist, out, target и node_modules исключаются. Изменения запускают полную пересборку в отдельном временном каталоге. Успешная генерация заменяет старую; при ошибке браузер показывает прежнюю страницу и уведомление, а терминал — диагностику. После исправления браузер автоматически перезагружается. Для запуска требуется первая успешная сборка.

Веб-артефакты не модифицируются на диске: скрипт обновления добавляется только к HTTP-ответу режима dev через сериализатор Линотипа. Обычная сборка и preview не содержат этого runtime. Обновляется вся страница, не отдельные компоненты; клиентское состояние в памяти теряется. Обрабатываются обычные сохранения файлов, а не все возможные изменения с сохранением прежних метаданных. Java-провайдеры выполняются с системными правами и требуют --trusted-java. Ctrl+C завершает сеанс.

## Диагностика и кэширование (0.6.0 Alpha)

```bash
linotype check Project.java --trusted-java --report-json
linotype dev Project.java --trusted-java --backend teavm --report-json
linotype dev Project.java --trusted-java --no-cache
```

BuildDiagnostic содержит код, уровень, этап, файл, строку, столбец и сообщение. Позиции javac сохраняются для Java-провайдера и обоих клиентских компиляторов. Для ошибок без доступной позиции используются -1 и общий код этапа. BuildReport содержит результат генерации, выбранный бэкенд, измеренные длительности загрузки проекта, клиентской компиляции и экспорта, признак попадания в кэш и диагностику. --report-json печатает JSON одной строкой в stderr, обычный текстовый вывод остаётся. Отчёт относится к генерации проекта, не к последующему копированию каталога назначения.

В dev встроенные компиляторы используют однозаписный кэш в памяти сеанса. SHA-256 учитывает содержимое клиентского файла и файлов classpath, версию JVM и идентификатор бэкенда; ошибки не сохраняются. Нечитаемые/слишком большие входы обходят кэш (256 MiB, 20000 файлов). При изменении входов во время компиляции результат не кэшируется. --no-cache отключает оптимизацию. Модель и ресурсы продолжают пересобираться полностью. Кэш не является постоянным, не распространяется на сторонние провайдеры и не обещает ускорения для всех проектов.


## Linotype UI — базовый слой (0.6.0 Alpha)

Новые фабрики `ru.astronika.linotype.ui.Ui` создают узлы общей модели проекта: textField, checkBox, select, slider, column, row, grid, label, heading, button. Начальные значения и ограничения хранятся в ControlSpec. Старые JSON и Java-конструкторы поддерживаются; дополнительные поля схемы 1 опциональны. ProjectModel поддерживает общий initializer.

State<T> предоставляет синхронные наблюдаемые значения и подписки, Bindings связывает их с текстом, значениями полей, флажками и доступностью кнопок. Двунаправленное взаимодействие строится явным обработчиком input/change, который записывает прочитанное значение в State. Реактивный API рассчитан на TeaVM. source-js поддерживает привязку простых обработчиков input/change, но не полноценные State и чтение контролов. Нет автоматического diff дерева, планировщика обновлений, списочных привязок и полного UI toolkit.

```bash
bash ./gradlew :example:generateUiDemo
bash ./gradlew -PbrowserChecks=true :browser-checks:run
```

Демонстрация: example/build/ui-site/index.html. Браузерные проверки покрывают ввод имени, выбор режима, ползунок, флажок, вычисление, сброс и отсутствие горизонтального переполнения.


## Data views (0.6.1 Alpha)

Ui.table, Ui.dataList и Ui.tree используют неизменяемый DataSpec: столбцы, записи со стабильными ключами, дочерние записи и выбранный ключ. Таблица экспортируется семантически, дерево использует раскрываемые ветви, выбор выполняется нативными кнопками. DataSpec.withItems сохраняет существующий выбранный ключ или очищает его при удалении записи. DataViews.bind/replace/select/selectedKey поддерживаются в TeaVM. Замена данных использует DOM-операции с текстом, не HTML-шаблоны; делегирование событий сохраняет обработчики после обновления. Ветви и фокус по возможности сохраняются по ключу. Сортировку и фильтрацию задаёт обычный Java-код, пример DataDemo/DataClient. В source-js доступно базовое событие выбора, но не динамический API DataViews. Один выбранный ключ, без виртуализации, редактирования ячеек и полной клавиатурной ARIA tree-навигации.

```bash
bash ./gradlew :example:generateDataDemo
```
Результат: example/build/data-site/index.html.


## Widgets (0.6.2 Alpha)

Ui.tabs/tab, dialog, menu и contextMenu расширяют модель проекта. Вкладки поддерживают стрелки, Home/End, сохраняют содержимое и значения полей при переключении; диалоги используют нативный модальный режим браузера и Escape. Меню открываются кнопкой, контекстное также правым кликом по поверхности или Shift+F10. Доступны стрелки, Home/End, Enter, Escape, закрытие снаружи, восстановление фокуса. Действия меню — обычные Java-обработчики кнопок. WidgetRuntime добавляется только в проекты с такими компонентами; обе цели компиляции используют его одинаково. Дополнительные DOM-ID проверяются существующим сериализатором. Состояние вкладок сохраняется в пределах страницы, не между перезагрузками. Пока нет программного API открытия окон, вложенных подменю, автоматической локализации кнопки Close и длинного нажатия; на сенсорных устройствах используется явная кнопка контекстного меню.

```bash
bash ./gradlew :example:generateWidgets :example:generateTeaVmWidgets
```
Примеры в example/build/widgets-source-js и widgets-teavm.
