# Spring Boot JPA Demo

A basic Employee CRUD REST API using Java 17, Spring Boot, Spring Web, Spring Data JPA, Hibernate, and an H2 in-memory database.

## Requirements
- JDK 17+
- Maven 3.6+

## Run
From the project root:

```bash
mvn clean spring-boot:run
```

The application starts at `http://localhost:8080`.

## API endpoints

| Method | URL | Description |
|---|---|---|
| POST | `/api/employees` | Create employee |
| GET | `/api/employees` | Get all employees |
| GET | `/api/employees/{id}` | Get employee by ID |
| PUT | `/api/employees/{id}` | Update employee |
| DELETE | `/api/employees/{id}` | Delete employee |
| GET | `/api/employees/department/{department}` | Find by department |
| GET | `/api/employees/search?name=ram` | Search by name |

### Create employee example

```http
POST http://localhost:8080/api/employees
Content-Type: application/json
```

```json
{
  "name": "Ramesh",
  "email": "ramesh@gmail.com",
  "department": "IT"
}
```

## H2 Console
Open `http://localhost:8080/h2-console` and use:

- JDBC URL: `jdbc:h2:mem:employeedb`
- Username: `sa`
- Password: (leave blank)

Example SQL:

```sql
SELECT * FROM EMPLOYEES;
```

Note: H2 is an in-memory database. Data is cleared when the application stops.
