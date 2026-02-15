# NASy — Ассистент для Synology NAS

Android-приложение для управления файлами, музыкой, фото и книгами на вашем Synology NAS.

## Скачать

[Скачать APK (v1.0.0)](releases/app-release.apk)

## Возможности

- **Файлы** — просмотр, поиск, скачивание файлов с NAS
- **Музыка** — потоковое воспроизведение, альбомы, артисты, избранное
- **Фото** — просмотр из Synology Photos, полноэкранный просмотр, навигация свайпом
- **Книги** — встроенная читалка PDF, EPUB, FB2, TXT с озвучкой (TTS), закладками и сохранением позиции
- **Загрузки** — управление задачами Download Station
- **Чат-ассистент** — AI-ассистент с голосовым вводом

## Требования

- Android 8.0+ (API 26)
- Сервер NASy, развёрнутый на вашем Synology NAS (см. инструкцию ниже)

---

## Установка серверной части NASy

Серверная часть NASy — это набор микросервисов, который разворачивается на Synology NAS через Docker.

### Способ 1: Docker Compose (рекомендуется)

#### Шаг 1. Подключитесь к NAS по SSH

```bash
ssh admin@192.168.1.100
```

#### Шаг 2. Клонируйте репозиторий

```bash
git clone https://github.com/bigbox8/NASY.git
cd NASY
```

#### Шаг 3. Настройте переменные окружения

```bash
cp .env.example .env
nano .env
```

**Обязательные параметры:**

| Переменная | Описание |
|---|---|
| `TELEGRAM_TOKEN` | Токен бота (получить у @BotFather) |
| `ADMIN_USER_ID` | Ваш Telegram ID (получить у @userinfobot) |
| `API_KEY` | API-ключ LLM (OpenAI, OpenRouter и т.д.) |
| `BASE_URL` | Endpoint LLM-провайдера (напр. `https://openrouter.ai/api/v1`) |
| `MODEL_NAME` | Модель (напр. `openai/gpt-4-turbo`) |

**Параметры NAS (опционально, можно настроить через Admin UI):**

| Переменная | Описание |
|---|---|
| `SYNOLOGY_HOST` | URL вашего NAS (напр. `http://192.168.1.100:5000`) |
| `SYNOLOGY_USERNAME` | Логин NAS |
| `SYNOLOGY_PASSWORD` | Пароль NAS |

#### Шаг 4. Создайте Docker-секреты

```bash
mkdir -p secrets
echo "ваш-telegram-token" > secrets/telegram_token.txt
echo "ваш-api-key" > secrets/api_key.txt
echo "https://openrouter.ai/api/v1" > secrets/base_url.txt
echo "openai/gpt-4-turbo" > secrets/model_name.txt
echo "пароль-для-админки" > secrets/admin_password.txt
```

#### Шаг 5. Запустите

```bash
chmod +x deploy.sh
./deploy.sh
```

Или вручную:

```bash
docker-compose up -d --build
```

#### Шаг 6. Проверьте работу

```bash
docker-compose ps
```

Все сервисы должны быть в статусе `Up`.

#### Шаг 7. Откройте Admin Panel

- URL: `http://ваш-nas-ip:3000`
- Логин: `admin`
- Пароль: из `secrets/admin_password.txt`

В Admin Panel настройте подключение к NAS (раздел Config).

---

### Способ 2: SPK-пакет (без Docker)

Для NAS без Docker можно установить серверную часть как нативный пакет Synology.

1. Скачайте `.spk` файл из [Releases](https://github.com/bigbox8/NASY/releases)
2. Откройте **Центр пакетов** на вашем NAS
3. Нажмите **Установка вручную**
4. Выберите `.spk` файл
5. Следуйте инструкциям мастера установки

SPK разворачивает FastAPI-сервер на порту **8800**.

---

## Настройка приложения

1. Установите APK на Android-устройство
2. При первом запуске введите IP-адрес и порт сервера NASy:
   - Для Docker: IP вашего NAS, порт `4000`
   - Для SPK: IP вашего NAS, порт `8800`
3. Зарегистрируйтесь или войдите
4. Готово!

## Порты

| Сервис | Порт | Описание |
|---|---|---|
| Core API | 4000 | Основной API (для приложения) |
| Admin Panel | 3000 | Веб-панель администратора |
| NAS MCP | 8600 | Интеграция с Synology |
| NAS Indexer | 8700 | Индексация файлов |
| SPK Server | 8800 | Нативный пакет Synology |

## Безопасность

- Все данные передаются только в локальной сети
- Приложение не отправляет данные третьим сторонам
- Авторизация через JWT-токены
- Admin Panel защищена Basic Auth

## Лицензия

MIT
