# Автосервіс

Локальний Python-вебзастосунок перенесення Java-ПР2–ПР4 за MVC і DIP.

## Вимоги

- Python 3.11 або новіша версія
- [uv](https://docs.astral.sh/uv/)

## Встановлення

```sh
uv sync --locked
```

## Тестування

```sh
uv run pytest
```

Повні перевірки використовують тимчасові SQLite-бази. Робоча база
`data/autoservice.db` тестами не читається й не змінюється.

## Запуск

```sh
uv run python -m app.main
```

Вебсторінка: `http://localhost:8080/`

Маршрути:

| Метод | Маршрут | Успіх |
|---|---|---|
| GET | `/api/autoservice` | 200 |
| POST | `/api/autoservice` | 201 |
| PUT | `/api/autoservice/{taskId}` | 200 |
| DELETE | `/api/autoservice/{taskId}` | 200 |

Некоректне введення повертає 400, невідомий `taskId` — 404 з повідомленням
«Ремонтну роботу не знайдено», а предметна відмова — 409.

## Технології

- FastAPI
- SQLite через стандартний модуль `sqlite3`
- pytest
- uv

Робоча база зберігається у `data/autoservice.db`. Нова база не містить
seed-записів. Схема сумісна з Java-еталоном, а несумісна схема не мігрується
автоматично.
