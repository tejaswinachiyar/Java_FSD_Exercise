# Employee Management

Adapted from the supplied T.I.M.E. Employee Management Spring Boot guide: MongoDB replaces ArrayList; integer IDs use an atomic counter. Original DTOs, validation and seven endpoints retained.

Java 21, Maven, local MongoDB. Run `mvn clean install` then `mvn spring-boot:run`. Swagger: http://localhost:8082/swagger-ui/index.html. Database: employee_management_db. Use sample-data/employee-request.json as POST body (adjust joiningDate to today or future). Test create 201, list/get/update/delete/filter 200, duplicate 409, invalid 400, missing 404. Build and runtime verification pending.

