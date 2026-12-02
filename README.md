# InterviewPulse

Сервис вопросов с собеседований: каталог компаний, отзывы, модерация и поиск с опечатками.

## Что нужно установить

- [Docker Desktop](https://www.docker.com/products/docker-desktop/)
- [JDK 21](https://adoptium.net/)
- [Node.js 20+](https://nodejs.org/)
- PowerShell (уже есть в Windows)

Python 3 нужен только для кнопки «Продолжить с Google». Вход по логину и паролю работает без него.

## Запуск

В PowerShell из папки `Server`:

```powershell
cd Server
.\start.ps1
```

Скрипт сам создаст `Server/.env` из примера, соберёт сервисы и поднимет PostgreSQL, Keycloak, Meilisearch, question-service и API gateway.

Когда в конце появится сообщение, что gateway достучался до question-service, в другом окне запустите интерфейс:

```powershell
cd Client
npm install
npm run dev
```

Откройте адрес, который напечатает Vite, обычно http://localhost:5173.

## Учётные записи

| Логин | Пароль | Роль |
| --- | --- | --- |
| user | user | обычный пользователь |
| moderator | moderator | модератор |

Админка Keycloak: http://localhost:8080, логин `admin`, пароль `admin`.

API: http://127.0.0.1:8081.

## Google

Вход через Google необязателен. Чтобы включить его, впишите в `Server/.env` свои `GOOGLE_CLIENT_ID` и `GOOGLE_CLIENT_SECRET` и снова выполните `.\start.ps1`. В Google Cloud redirect URI должен быть:

`http://localhost:8080/realms/interviewpulse/broker/google/endpoint`

## Остановка

```powershell
cd Server
docker compose down
```
