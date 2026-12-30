# Aria-снимки карточки фото и таблицы people

Сняты через Playwright MCP на локальном стенде (ветка `lesson-08-homework`), пользователь `static-user-1`, окно 1200 px (если не указано другое). Метод: `locator.ariaSnapshot()`. Снимки приведены к текущей разметке (после правок: `aria-pressed` у «like», `progressbar "Loading photos"`, `table "People"`, ячейка имени как `rowheader`, признак ошибки в таблице, список в узкой раскладке). Имена кнопок строк (`Add`, `Remove`, `Cancel`, `Accept`, `Decline`) не менялись.

## Карточка фото (`role=article`)

Имя карточки: `<страна> <описание>`. Страна, описание и счётчик лайков доступны как текст.

### Своё фото, 0 лайков

```yaml
- article "Netherlands Амстердам!":
  - img "Амстердам!"
  - text: Netherlands
  - button "Photo actions"
  - paragraph: Амстердам!
  - button "like"
  - paragraph: 0 likes
```

### Своё фото, несколько лайков

```yaml
- article "France Париж!":
  - img "Париж!"
  - text: France
  - button "Photo actions"
  - paragraph: Париж!
  - button "like"
  - paragraph: 2 likes
```

### Своё фото, один лайк (единственное число)

```yaml
- article "United States Нью-Йорк!":
  - img "Нью-Йорк!"
  - text: United States
  - button "Photo actions"
  - paragraph: Нью-Йорк!
  - button "like"
  - paragraph: 1 like
```

### Чужое фото (лента «With friends»): нет кнопки «Photo actions»

```yaml
- article "Czech Republic Старая Прага завораживает!":
  - img "Старая Прага завораживает!"
  - text: Czech Republic
  - paragraph: Старая Прага завораживает!
  - button "like"
  - paragraph: 0 likes
```

### Чужое фото, один лайк

```yaml
- article "Thailand Обожаю Таиланд!":
  - img "Обожаю Таиланд!"
  - text: Thailand
  - paragraph: Обожаю Таиланд!
  - button "like"
  - paragraph: 1 like
```

### После нажатия «like» (счётчик 1 → 2, кнопка получает `[pressed]`)

```yaml
- article "Thailand Обожаю Таиланд!":
  - img "Обожаю Таиланд!"
  - text: Thailand
  - paragraph: Обожаю Таиланд!
  - button "like"
  - paragraph: 2 likes
```

### Загрузка ленты: `GetFeed` удержан

```yaml
- progressbar "Loading photos"
```

### Меню «Photo actions» (вне карточки, `role=menu`)

```yaml
- menu:
  - menuitem "Edit"
  - menuitem "Delete"
```

## Таблица people (карточка `Card` с полем поиска)

### Пустые вкладки: Friends, Income invitations, Outcome invitations (у `static-user-1` нет связей)

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- paragraph: There are no users yet
```

### Загрузка: `GetPeople` удержан

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- progressbar "Loading people":
  - img
```

### All People, настоящие данные (все строки со статусом «не друг»)

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- table "People":
  - rowgroup:
    - row "Avatar Username Name Surname Location Actions":
      - columnheader "Avatar"
      - columnheader "Username"
      - columnheader "Name"
      - columnheader "Surname"
      - columnheader "Location"
      - columnheader "Actions"
  - rowgroup:
    - row "Alex --- --- Russian Federation Add":
      - cell
      - rowheader "Alex"
      - cell "---"
      - cell "---"
      - cell "Russian Federation"
      - cell "Add":
        - button "Add"
    - row "static-user-2 --- --- Russian Federation Add":
      - cell
      - rowheader "static-user-2"
      - cell "---"
      - cell "---"
      - cell "Russian Federation"
      - cell "Add":
        - button "Add"
    - row "static-user-3 --- --- Russian Federation Add":
      - cell
      - rowheader "static-user-3"
      - cell "---"
      - cell "---"
      - cell "Russian Federation"
      - cell "Add":
        - button "Add"
```

### Строки в четырёх состояниях

Ответ `GetPeople` подменён на лету через `page.route`: `friendStatus` строк по порядку `NOT_FRIEND`, `FRIEND`, `INVITATION_SENT`, `INVITATION_RECEIVED`. Четвёртая строка `demo_user_3` синтетическая. В базу ничего не писалось.

```yaml
- row "Alex --- --- Russian Federation Add":
  - cell
  - rowheader "Alex"
  - cell "---"
  - cell "---"
  - cell "Russian Federation"
  - cell "Add":
    - button "Add"
- row "static-user-2 --- --- Russian Federation Remove":
  - cell
  - rowheader "static-user-2"
  - cell "---"
  - cell "---"
  - cell "Russian Federation"
  - cell "Remove":
    - button "Remove"
- row "static-user-3 --- --- Russian Federation Waiting... Cancel":
  - cell
  - rowheader "static-user-3"
  - cell "---"
  - cell "---"
  - cell "Russian Federation"
  - cell "Waiting... Cancel":
    - text: Waiting...
    - button "Cancel"
- row "demo_user_3 --- --- Russian Federation Accept Decline":
  - cell
  - rowheader "demo_user_3"
  - cell "---"
  - cell "---"
  - cell "Russian Federation"
  - cell "Accept Decline":
    - button "Accept"
    - button "Decline"
```

### Узкая раскладка (окно 600 px, меньше брейкпоинта `md`): таблицы нет, строки стали списком `list "People"` из `listitem "<username>"`

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- list "People":
  - listitem "Alex":
    - paragraph: Alex
    - paragraph: "---"
    - paragraph: Russian Federation
    - button "Add"
  - listitem "static-user-2":
    - paragraph: static-user-2
    - paragraph: "---"
    - paragraph: Russian Federation
    - button "Add"
  - listitem "static-user-3":
    - paragraph: static-user-3
    - paragraph: "---"
    - paragraph: Russian Federation
    - button "Add"
```

## Входящие приглашения (вкладка «Income invitations», операция `GetInvitations`)

Ответ подменён через `page.route` с `route.fulfill`, остальные операции идут на настоящий бэкенд. Тело стаба: `data.user.{id, incomeInvitations.{edges, pageInfo}}`, у `friendStatus` значение `INVITATION_RECEIVED`. В стабе должен стоять настоящий `id` пользователя (берётся из `route.fetch()`): с чужим `id` корневое поле `user` в кэше Apollo переключается на другую запись, и список не отрисовывается.

### Три приглашения: имя и фамилия, без имени, только имя

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- table "People":
  - rowgroup:
    - row "Avatar Username Name Surname Location Actions":
      - columnheader "Avatar"
      - columnheader "Username"
      - columnheader "Name"
      - columnheader "Surname"
      - columnheader "Location"
      - columnheader "Actions"
  - rowgroup:
    - row "inviter_1 Anna Petrova Russian Federation Accept Decline":
      - cell
      - rowheader "inviter_1"
      - cell "Anna"
      - cell "Petrova"
      - cell "Russian Federation"
      - cell "Accept Decline":
        - button "Accept"
        - button "Decline"
    - row "inviter_2 --- --- Russian Federation Accept Decline":
      - cell
      - rowheader "inviter_2"
      - cell "---"
      - cell "---"
      - cell "Russian Federation"
      - cell "Accept Decline":
        - button "Accept"
        - button "Decline"
    - row "inviter_3 Ivan --- Russian Federation Accept Decline":
      - cell
      - rowheader "inviter_3"
      - cell "Ivan"
      - cell "---"
      - cell "Russian Federation"
      - cell "Accept Decline":
        - button "Accept"
        - button "Decline"
```

### Пустой список

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- paragraph: There are no users yet
```

### Загрузка: `GetInvitations` удержан

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- progressbar "Loading people":
  - img
```

### Ошибка: ответ `INTERNAL_ERROR`

Над карточкой появляется `alert`, а сама карточка показывает только поле поиска: текста пустого состояния нет, потому что компонент получает признак ошибки.

```yaml
- alert:
  - text: Can not load data
  - button "Retry"
```

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
```

### Узкая раскладка (окно 600 px, меньше брейкпоинта `md`): таблицы нет, строки стали списком `list "People"` из `listitem "<username>"`

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- list "People":
  - listitem "inviter_1":
    - paragraph: inviter_1
    - paragraph: Anna Petrova
    - paragraph: Russian Federation
    - button "Accept"
    - button "Decline"
  - listitem "inviter_2":
    - paragraph: inviter_2
    - paragraph: "---"
    - paragraph: Russian Federation
    - button "Accept"
    - button "Decline"
  - listitem "inviter_3":
    - paragraph: inviter_3
    - paragraph: Ivan
    - paragraph: Russian Federation
    - button "Accept"
    - button "Decline"
```

## Исходящие приглашения (вкладка «Outcome invitations», операция `GetOutcomeInvitations`)

Подмена такая же, как для входящих: `route.fulfill` с телом `data.user.{id, outcomeInvitations.{edges, pageInfo}}`, настоящий `id` пользователя берётся из `route.fetch()`, у строк `friendStatus` равен `INVITATION_SENT`.

### Три приглашения: имя и фамилия, без имени, только имя

В ячейке действий текст `Waiting...` и кнопка `Cancel`.

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- table "People":
  - rowgroup:
    - row "Avatar Username Name Surname Location Actions":
      - columnheader "Avatar"
      - columnheader "Username"
      - columnheader "Name"
      - columnheader "Surname"
      - columnheader "Location"
      - columnheader "Actions"
  - rowgroup:
    - row "invitee_1 Anna Petrova Russian Federation Waiting... Cancel":
      - cell
      - rowheader "invitee_1"
      - cell "Anna"
      - cell "Petrova"
      - cell "Russian Federation"
      - cell "Waiting... Cancel":
        - text: Waiting...
        - button "Cancel"
    - row "invitee_2 --- --- Russian Federation Waiting... Cancel":
      - cell
      - rowheader "invitee_2"
      - cell "---"
      - cell "---"
      - cell "Russian Federation"
      - cell "Waiting... Cancel":
        - text: Waiting...
        - button "Cancel"
    - row "invitee_3 Ivan --- Russian Federation Waiting... Cancel":
      - cell
      - rowheader "invitee_3"
      - cell "Ivan"
      - cell "---"
      - cell "Russian Federation"
      - cell "Waiting... Cancel":
        - text: Waiting...
        - button "Cancel"
```

### Пустой список

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- paragraph: There are no users yet
```

### Загрузка: `GetOutcomeInvitations` удержан

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- progressbar "Loading people":
  - img
```

### Ошибка: ответ `INTERNAL_ERROR`

Как и у входящих: `alert` над карточкой и одновременно текст пустого состояния в карточке.

```yaml
- alert:
  - text: Can not load data
  - button "Retry"
```

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
```

### Узкая раскладка (окно 600 px, меньше брейкпоинта `md`): таблицы нет, строки стали списком `list "People"` из `listitem "<username>"`

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- list "People":
  - listitem "invitee_1":
    - paragraph: invitee_1
    - paragraph: Anna Petrova
    - paragraph: Russian Federation
    - text: Waiting...
    - button "Cancel"
  - listitem "invitee_2":
    - paragraph: invitee_2
    - paragraph: "---"
    - paragraph: Russian Federation
    - text: Waiting...
    - button "Cancel"
  - listitem "invitee_3":
    - paragraph: invitee_3
    - paragraph: Ivan
    - paragraph: Russian Federation
    - text: Waiting...
    - button "Cancel"
```

## Друзья (вкладка «Friends», операция `GetFriends`)

Подмена такая же: `route.fulfill` с телом `data.user.{id, friends.{edges, pageInfo}}`, настоящий `id` пользователя берётся из `route.fetch()`, у строк `friendStatus` равен `FRIEND`.

### Три друга: имя и фамилия, без имени, только имя

В ячейке действий одна кнопка `Remove`.

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- table "People":
  - rowgroup:
    - row "Avatar Username Name Surname Location Actions":
      - columnheader "Avatar"
      - columnheader "Username"
      - columnheader "Name"
      - columnheader "Surname"
      - columnheader "Location"
      - columnheader "Actions"
  - rowgroup:
    - row "friend_1 Anna Petrova Russian Federation Remove":
      - cell
      - rowheader "friend_1"
      - cell "Anna"
      - cell "Petrova"
      - cell "Russian Federation"
      - cell "Remove":
        - button "Remove"
    - row "friend_2 --- --- Russian Federation Remove":
      - cell
      - rowheader "friend_2"
      - cell "---"
      - cell "---"
      - cell "Russian Federation"
      - cell "Remove":
        - button "Remove"
    - row "friend_3 Ivan --- Russian Federation Remove":
      - cell
      - rowheader "friend_3"
      - cell "Ivan"
      - cell "---"
      - cell "Russian Federation"
      - cell "Remove":
        - button "Remove"
```

### Пустой список

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- paragraph: There are no users yet
```

### Загрузка: `GetFriends` удержан

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- progressbar "Loading people":
  - img
```

### Ошибка: ответ `INTERNAL_ERROR`

Как на остальных вкладках: `alert` над карточкой и одновременно текст пустого состояния в карточке.

```yaml
- alert:
  - text: Can not load data
  - button "Retry"
```

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
```

### Узкая раскладка (окно 600 px, меньше брейкпоинта `md`): таблицы нет, строки стали списком `list "People"` из `listitem "<username>"`

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- list "People":
  - listitem "friend_1":
    - paragraph: friend_1
    - paragraph: Anna Petrova
    - paragraph: Russian Federation
    - button "Remove"
  - listitem "friend_2":
    - paragraph: friend_2
    - paragraph: "---"
    - paragraph: Russian Federation
    - button "Remove"
  - listitem "friend_3":
    - paragraph: friend_3
    - paragraph: Ivan
    - paragraph: Russian Federation
    - button "Remove"
```

## Все пользователи (вкладка «All People», операция `GetPeople`)

Подмена такая же: `route.fulfill`, тело `data.users.{edges, pageInfo}` (без обёртки `user`, поэтому настоящий `id` пользователя не нужен), у строк `friendStatus` равен `NOT_FRIEND`. Строки в других статусах (`FRIEND`, `INVITATION_SENT`, `INVITATION_RECEIVED`) показаны выше, в разделе «Строки в четырёх состояниях».

### Три пользователя: имя и фамилия, без имени, только имя

В ячейке действий одна кнопка `Add`.

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- table "People":
  - rowgroup:
    - row "Avatar Username Name Surname Location Actions":
      - columnheader "Avatar"
      - columnheader "Username"
      - columnheader "Name"
      - columnheader "Surname"
      - columnheader "Location"
      - columnheader "Actions"
  - rowgroup:
    - row "person_1 Anna Petrova Russian Federation Add":
      - cell
      - rowheader "person_1"
      - cell "Anna"
      - cell "Petrova"
      - cell "Russian Federation"
      - cell "Add":
        - button "Add"
    - row "person_2 --- --- Russian Federation Add":
      - cell
      - rowheader "person_2"
      - cell "---"
      - cell "---"
      - cell "Russian Federation"
      - cell "Add":
        - button "Add"
    - row "person_3 Ivan --- Russian Federation Add":
      - cell
      - rowheader "person_3"
      - cell "Ivan"
      - cell "---"
      - cell "Russian Federation"
      - cell "Add":
        - button "Add"
```

### Пустой список

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- paragraph: There are no users yet
```

### Загрузка: `GetPeople` удержан

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- progressbar "Loading people":
  - img
```

### Ошибка: ответ `INTERNAL_ERROR`

Как на остальных вкладках: `alert` над карточкой и одновременно текст пустого состояния в карточке.

```yaml
- alert:
  - text: Can not load data
  - button "Retry"
```

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
```

### Узкая раскладка (окно 600 px, меньше брейкпоинта `md`): таблицы нет, строки стали списком `list "People"` из `listitem "<username>"`

```yaml
- textbox "search people":
  - /placeholder: Search people
- button "search"
- list "People":
  - listitem "person_1":
    - paragraph: person_1
    - paragraph: Anna Petrova
    - paragraph: Russian Federation
    - button "Add"
  - listitem "person_2":
    - paragraph: person_2
    - paragraph: "---"
    - paragraph: Russian Federation
    - button "Add"
  - listitem "person_3":
    - paragraph: person_3
    - paragraph: Ivan
    - paragraph: Russian Federation
    - button "Add"
```
