# Lumen V60 Pro Optimized

Клиентский визуальный мод для **Minecraft 1.21.11** (Fabric, Java 21).

## Возможности
- **LiquidGlass** — стеклянный интерфейс: преломление и блики; фон размывается двухпроходным Kawase blur на буфере в 4 раза меньше экрана и только пока открыто меню.
- **CustomSky** — 12 процедурных панорам; развёртка и UV выровнены (формат вершин совпадает с пайплайном), горизонт совпадает с мировым, стыки ровные, стабильно с Sodium.
- **TargetESP** — Ghosts, Jello, Marker, Soul (с проверкой глубины) и 7 прежних режимов.
- **PlayerGlow** — силуэтный контур-свечение по частям тела с depth-test (не просвечивает сквозь стены). Режимы: себя / друзья / все.
- **JumpCircles** — 5 стилей: Pulse, Vortex, Double Ring, Shockwave, Hexagon.
- **HitParticles** — Sparks, Orbs, Stars, Shards, Bloom Flash (и обычная пыль Dust); отскок от блоков.
- **Particle Bloom** — настраиваемое свечение игровых частиц (криты, зелья, порталы, взрывы): интенсивность и радиус.
- **Trails** — светящиеся шлейфы за игроком, стрелами и жемчугом Эндера с Bloom.
- **Новые шлейфы** — Фантомы, Сферы, Энерголиния (неоновая лента — «Лента»).
- **SwingAnimation** — взмахи Разворот, Мельница, Диагональ, Волна; блок 1.7 и прыгающий; видно и от третьего лица (F5).
- **Music** — отдельная вкладка-плеер LiquidGlass: карточки треков с иконкой ноты, Play/Pause, След/Пред, Shuffle, Repeat, поиск, громкость, мини-HUD. Треки из `.minecraft/lumen_music` (создаётся автоматически).
- **UiSounds** — мягкие стеклянные клики и звуки открытия/закрытия меню.
- **Bloom**, кастомное небо, HUD, 40 встроенных ресурспаков, косметика.

- **Dynamic Light** (Visuals → Динамический свет) — свет от факела, фонаря и других предметов в руке, цветная аура под ногами и отблески кругов прыжка и ударов на земле; чанки не перестраиваются.

## Оптимизации (Настройки → Производительность)
- Ultra FPS; буст мобов (дальность, лимит толпы, тени).
- Отсечение сундуков, табличек, рамок вдали и за спиной.
- Без бликов зачарований, без погоды и частиц порталов и взрывов.
- Низкое пламя, без воды поверх экрана.
- Быстрый свет, быстрые частицы, очистка кэшей при смене мира.
- FPS Boost, Smart FPS, Lite Effects.
- Внутри мода: кэш ширин строк, меньше элементов на скругления, отсечение карточек меню, шлейфы без лишнего мусора.

## Сборка
Нужны **JDK 21** и Gradle 9.2+ (или wrapper):
```bash
python3 tools/menu_bg.py   # фон главного меню
./gradlew build
```
Готовый мод: `build/libs/Lumen_v60-60.0.0.jar`.
Установка: Fabric Loader ≥ 0.18 + Fabric API для 1.21.11, jar в папку `mods`.

Workflow **Finalize Build** (`.github/workflows/finalize.yml`) генерирует фон, собирает jar и выкладывает артефактом `Lumen_v60-jar`. Бинарники в корне не хранятся.

## Музыка
Положите `.ogg` / `.wav` в `.minecraft/lumen_music`. Пакетное сжатие любых MP3/WAV в лёгкий `.ogg`:
```bash
python3 tools/compress_music.py "D:/Music" --out ".minecraft/lumen_music" --bitrate 112
```
(нужен ffmpeg в PATH; многопоточно, ~1 МБ на трек).

## Генерация ассетов (Python)
Скрипты в `tools/` рисуют текстуры и модели с нуля (нужны `numpy` и `Pillow`):
```bash
python3 tools/menu_bg.py  # фон главного меню
python3 tools/sky.py      # панорама заката
python3 tools/aurora.py   # панорама с северным сиянием
python3 tools/skies.py    # 10 панорам
python3 tools/glow.py     # текстуры свечения
python3 tools/ui.py       # маски стекла
python3 tools/bloom.py    # 125 post_effect для Bloom
python3 tools/models.py   # PvP-мечи и объёмное оружие
```

## Структура
- `src/main/java/me/armorhud/` — код мода.
- `src/main/resources/assets/armorhud/` — шейдеры, текстуры, модели, звуки, post-эффекты.
- `src/main/resources/resourcepacks/` — встроенные ресурспаки.
- `.github/workflows/finalize.yml` — сборка jar в GitHub Actions.
