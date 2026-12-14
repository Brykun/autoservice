# Tasks: Вебінтерфейс автосервісу за MVC

**Input**: Design documents from `/specs/004-autoservice-mvc-web/`

**Prerequisites**: plan.md (required), spec.md (required), research.md, data-model.md, contracts/

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Initialize the web and MVC implementation without changing the existing domain specifications.

- [X] T001 Add Javalin 6, Jackson databind, and SLF4J Simple dependencies to pom.xml
- [X] T002 Create the static web directories in src/main/resources/public/
- [X] T003 Create placeholder static entry points at src/main/resources/public/index.html, src/main/resources/public/script.js, and src/main/resources/public/style.css

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core model, persistence, and MVC contracts that block every user story.

**CRITICAL**: No user story work can begin until this phase is complete.

- [X] T004 Add the stable taskId field and immutable identifier behavior to src/main/java/ua/autoservice/RepairTask.java
- [X] T005 Add description-and-price editing and forbidden completed/edit/delete checks to src/main/java/ua/autoservice/WorkOrder.java
- [X] T006 Add model-level OperationResult and status-kind handling to src/main/java/ua/autoservice/WorkOrder.java
- [X] T007 Set new WorkOrder objects to ESTIMATE_PREPARED and WO-DEMO in src/main/java/ua/autoservice/WorkOrder.java
- [X] T008 Replace repository-derived repair-task IDs with the stable taskId field in src/main/java/ua/autoservice/SqliteWorkOrderRepository.java
- [X] T009 Add repair-task load, insert, update, transaction, and stale-row deletion support for taskId in src/main/java/ua/autoservice/SqliteWorkOrderRepository.java
- [X] T010 Create src/main/java/ua/autoservice/AutoServiceController.java as a thin constructor-injected model coordinator
- [X] T011 Create src/main/java/ua/autoservice/AutoServiceWebView.java to map model results to Ukrainian HTTP responses
- [X] T012 Create src/main/java/ua/autoservice/WebServer.java and src/main/java/ua/autoservice/JavalinWebServer.java for the server abstraction
- [X] T013 Bind WebServer to JavalinWebServer and retain Constructor Injection in src/main/java/ua/autoservice/AutoServiceModule.java
- [X] T014 Replace console demo startup with MVC startup on port 8080 in src/main/java/ua/autoservice/Main.java

**Checkpoint**: Foundation is ready; user story implementation can proceed.

---

## Phase 3: User Story 1 - Viewing Repair Tasks (Priority: P1) MVP

**Goal**: Display every saved repair task and its attributes without creating seed data.

**Independent Test**: Open a new database and verify an empty list; add or restore records and verify taskId, description, normalized price, additional, approvalStatus, and completed are displayed after restart.

- [X] T015 [P] [US1] Implement read behavior in src/main/java/ua/autoservice/WorkOrder.java for a stable WO-DEMO task collection
- [X] T016 [P] [US1] Implement list formatting in src/main/java/ua/autoservice/AutoServiceWebView.java with ok=true, Ukrainian message, and tasks
- [X] T017 [US1] Implement GET /api/autoservice in src/main/java/ua/autoservice/JavalinWebServer.java (depends on T010-T012)
- [X] T018 [P] [US1] Build the page shell and attributes table in src/main/resources/public/index.html
- [X] T019 [P] [US1] Load GET /api/autoservice and render tasks in src/main/resources/public/script.js

**Checkpoint**: User Story 1 is functional and independently testable.

---

## Phase 4: User Story 2 - Adding and Editing Repair Tasks (Priority: P1)

**Goal**: Create and edit repair tasks through server-validated MVC operations.

**Independent Test**: Add a normal task and an additional task, edit description and price, then verify 201/200 responses, normalization, stable taskId, Ukrainian errors, and no partial changes on invalid input or forbidden state.

- [X] T020 [P] [US2] Implement normal add and additional-task intent selection in src/main/java/ua/autoservice/WorkOrder.java
- [X] T021 [P] [US2] Implement create and update operations and Ukrainian OperationResult messages in src/main/java/ua/autoservice/WorkOrder.java
- [X] T022 [US2] Parse POST and PUT request values and invoke model intent in src/main/java/ua/autoservice/AutoServiceController.java
- [X] T023 [US2] Map POST success to HTTP 201 and PUT success to HTTP 200 in src/main/java/ua/autoservice/AutoServiceWebView.java
- [X] T024 [US2] Map invalid input to HTTP 400 and forbidden edits to HTTP 409 in src/main/java/ua/autoservice/AutoServiceWebView.java
- [X] T025 [US2] Implement POST /api/autoservice and PUT /api/autoservice/{id} in src/main/java/ua/autoservice/JavalinWebServer.java
- [X] T026 [P] [US2] Add add/edit form controls and the additional checkbox in src/main/resources/public/index.html
- [X] T027 [P] [US2] Send POST and PUT JSON requests, show responses, and reload the list in src/main/resources/public/script.js

**Checkpoint**: User Stories 1 and 2 are functional and independently testable.

---

## Phase 5: User Story 3 - Deleting Repair Tasks and Handling Refusals (Priority: P2)

**Goal**: Delete allowed repair tasks with browser confirmation and provide clear server-backed success or refusal responses.

**Independent Test**: Confirm deletion of an allowed task and verify persistent removal; cancel confirmation; attempt completed or unknown task IDs and verify 409/404 with no model or database changes.

- [X] T028 [P] [US3] Implement delete lookup and completed/state refusal behavior in src/main/java/ua/autoservice/WorkOrder.java
- [X] T029 [US3] Implement deletion coordination and unknown-task Ukrainian result in src/main/java/ua/autoservice/AutoServiceController.java
- [X] T030 [US3] Map successful deletion to HTTP 200, unknown tasks to 404, and forbidden deletion to 409 in src/main/java/ua/autoservice/AutoServiceWebView.java
- [X] T031 [US3] Implement DELETE /api/autoservice/{id} in src/main/java/ua/autoservice/JavalinWebServer.java
- [X] T032 [P] [US3] Add confirmation and delete actions to each task row in src/main/resources/public/script.js
- [X] T033 [P] [US3] Style success, refusal, delete, border, and restrained blue-gray presentation in src/main/resources/public/style.css

**Checkpoint**: All user stories are independently functional.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Complete documentation, architecture diagrams, and end-to-end verification.

- [X] T034 Remove console demo startup and all console demos; delete src/main/java/ua/autoservice/HtmlReportWriter.java and remove every import, reference, construction, and documentation mention of it
- [X] T035 [P] Document MVC components, Maven startup, routes, validation, style, and SQLite persistence in README.md
- [X] T036 [P] Update docs/class.mmd with model, view, controller, and infrastructure namespaces
- [X] T037 [P] Update docs/sequence.mmd with model, view, controller, and infrastructure participant boxes
- [X] T038 [P] Create docs/component.puml with user actor, web node, database, MVC packages, and interfaces
- [X] T039 [P] Preserve all 719 existing ПР2 state-transition checks in src/test/java/ua/autoservice/StateTransitionTests.java and run them through Maven without replacing or reducing the baseline matrix
- [X] T040 [P] Create src/test/java/ua/autoservice/mvc/ModelOperationTests.java for server-side model validation, valid and forbidden CRUD operations, and no-mutation failure behavior
- [X] T041 [P] Create src/test/java/ua/autoservice/mvc/WebViewTests.java for Ukrainian responses and mapping to HTTP 200, 201, 400, 404, and 409
- [X] T042 [P] Create src/test/java/ua/autoservice/mvc/WebServerIntegrationTests.java for Javalin routes and end-to-end JSON contracts
- [X] T043 Verify HTTP 200 for successful read/edit/delete, HTTP 201 for successful create, HTTP 400 for invalid input, HTTP 404 for unknown taskId, and HTTP 409 for forbidden state changes
- [X] T044 Verify SQLite repair-task data survives application restart with unchanged taskId and all attributes
- [X] T045 Verify a new SQLite database at first startup contains no repair tasks or automatically created seed data
- [X] T046 Verify invalid input, unknown taskId, and forbidden state changes leave both the model collection and SQLite data unchanged, with no partial changes
- [X] T047 Verify all four routes: GET /api/autoservice, POST /api/autoservice, PUT /api/autoservice/{id}, and DELETE /api/autoservice/{id}
- [X] T048 Verify visual success and refusal presentation, restrained blue-gray styling, delete-button distinction, borders, and absence of animations
- [X] T049 Run mvn clean test and mvn package from the repository root
- [X] T050 Validate startup, routes, empty database behavior, CRUD persistence, and restart behavior from specs/004-autoservice-mvc-web/quickstart.md

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies; starts immediately.
- **Foundational (Phase 2)**: Depends on Setup completion; blocks all user story phases.
- **User Stories (Phase 3+)**: All depend on Foundational completion.
- **Polish (Phase 6)**: Depends on all selected user stories being complete.

### User Story Dependencies

- **User Story 1 (P1)**: Can start after Phase 2; has no dependency on User Stories 2 or 3.
- **User Story 2 (P1)**: Can start after Phase 2; uses the same WorkOrder and repository foundation but should be independently testable.
- **User Story 3 (P2)**: Can start after Phase 2; uses the shared view/controller/server foundation but should be independently testable.

### Within Each User Story

- Core model behavior before controller and HTTP routing.
- Controller and view contracts before Javalin route implementation.
- Static page structure and JavaScript behavior before end-to-end browser verification.
- Each story should pass its independent test criteria before moving to the next priority.

---

## Parallel Execution Examples

### User Story 1

```text
T015 [US1] Read behavior in WorkOrder
T016 [US1] List response formatting in AutoServiceWebView
T018 [US1] Page shell and table in index.html
T019 [US1] GET rendering in script.js
```

### User Story 2

```text
T020 [US2] Add/edit model behavior in WorkOrder
T026 [US2] Form markup in index.html
T027 [US2] POST/PUT JavaScript in script.js
```

### User Story 3

```text
T028 [US3] Delete model behavior in WorkOrder
T032 [US3] Delete confirmation in script.js
T033 [US3] Official-style CSS in style.css
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup.
2. Complete Phase 2: Foundational.
3. Complete Phase 3: User Story 1.
4. Validate empty and populated databases through GET and page rendering.
5. Stop before User Stories 2 and 3 if the MVP alone is required.

### Incremental Delivery

1. Complete Setup and Foundational.
2. Add User Story 1 as the MVP.
3. Add User Story 2 for create and edit operations.
4. Add User Story 3 for delete and refusal handling.
5. Complete Polish and cross-cutting documentation.

---

## Notes

- [P] tasks affect different files or independent work units.
- [US1], [US2], and [US3] labels identify user story implementation tasks only.
- Every task has an exact file path or repository command.
- Preserve existing domain specifications and state-transition checks.
