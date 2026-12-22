# Task Management Web App

Full-stack app: HTML/CSS/JavaScript, Java Spring Boot REST API, SQLite.

## Features
Create, view, edit, complete/undo and delete tasks; status filter, keyword search, sorting, overdue highlighting, dark mode, responsive layout.

## Setup
    Open in IntelliJ IDEA and run TaskApplication (Java 17 or newer).

Open http://127.0.0.1:5000. Run tests from TaskControllerTest.

## API
| Method | Endpoint | Success |
|---|---|---|
| POST | /tasks | 201 |
| GET | /tasks?status=&search=&sort=due or priority | 200 |
| GET | /tasks/<id> | 200 |
| PUT | /tasks/<id> | 200 |
| PATCH | /tasks/<id>/complete | 200 |
| DELETE | /tasks/<id> | 200 |

Errors: 400 bad input, 404 not found, 500 database error.

## Screenshots
![Desktop](screenshots/desktop.png)
![Mobile](screenshots/mobile.png)
