# PatientShield

PatientShield is a microservices-based application designed to manage patient information. The system is built using Java with the Spring Boot framework and demonstrates patterns for inter-service communication, including REST, gRPC, and event-driven messaging with Apache Kafka.

## Architecture

The system is composed of four main services, an API Gateway, and the necessary backing services (database, message broker), all containerized with Docker.

-   **API Gateway**: The single entry point for all client requests. It routes traffic to the appropriate downstream service.
-   **Patient Service**: The core service responsible for all CRUD (Create, Read, Update, Delete) operations on patient data.
-   **Billing Service**: A gRPC-based service that handles the creation of billing accounts for new patients.
-   **Analytics Service**: A Kafka consumer that listens for patient-related events and logs them, simulating an analytics or auditing function.
-   **PostgreSQL**: The relational database used by the Patient Service to persist patient data.
-   **Apache Kafka**: The message broker used for asynchronous, event-driven communication between services.

### Service Communication Flow

1.  A client sends an HTTP request to the **API Gateway** (e.g., to create a new patient).
2.  The **API Gateway** forwards the request to the **Patient Service**.
3.  The **Patient Service** processes the request, validates the data, and saves the new patient to the **PostgreSQL** database.
4.  After successfully creating the patient, the **Patient Service** performs two actions
    -   It makes a synchronous gRPC call to the **Billing Service** to create a billing account.
    -   It publishes a `PATIENT_CREATED` event to a **Kafka** topic.
5.  The **Analytics Service**, subscribed to the Kafka topic, consumes the event and logs the details for analytical purposes.

## Services Breakdown

### 1. API Gateway (`apigateway`)
-   **Framework**: Spring Cloud Gateway
-   **Port**: `4004`
-   **Responsibilities**: Acts as a reverse proxy, providing a unified entry point for clients. It routes requests starting with `/api/` to the Patient Service.

### 2. Patient Service (`patientservice`)
-   **Framework**: Spring Boot, Spring Data JPA
-   **Port**: `4000`
-   **Database**: PostgreSQL
-   **Responsibilities**:
    -   Exposes REST endpoints for patient management (`/patients`).
    -   Handles business logic and validation for patient data.
    -   Communicates with the database to persist patient information.
    -   Calls the Billing Service via gRPC when a new patient is created.
    -   Publishes patient creation events to Kafka using Protocol Buffers for serialization.

### 3. Billing Service (`billingservice`)
-   **Framework**: Spring Boot, gRPC
-   **Ports**: `4001` (HTTP), `9001` (gRPC)
-   **Responsibilities**:
    -   Exposes a gRPC service endpoint (`CreateBillingAccount`).
    -   Simulates the creation of a billing account for a patient.

### 4. Analytics Service (`analyticsservice`)
-   **Framework**: Spring Boot, Spring Kafka
-   **Port**: `4002`
-   **Responsibilities**:
    -   Listens to the `patient` topic on Kafka.
    -   Consumes and deserializes Protobuf messages.
    -   Logs the details of consumed events.

## Technologies Used
-   Java 17
-   Spring Boot
-   Spring Cloud Gateway
-   Spring Data JPA
-   Docker & Docker Compose
-   PostgreSQL
-   Apache Kafka
-   gRPC & Protocol Buffers (Protobuf)
-   Maven

## Prerequisites
-   [Docker](https://docs.docker.com/get-docker/)
-   [Docker Compose](https://docs.docker.com/compose/install/)

## Getting Started

Follow these steps to build the Docker images and run the entire application stack.

1.  **Clone the repository:**
    ```sh
    git clone https://github.com/alevvio/patientshield.git
    ```

2.  **Navigate to the project directory:**
    ```sh
    cd patientshield
    ```

3.  **Build and start all services using Docker Compose:**
    ```sh
    docker-compose up --build
    ```
    This command will build the Docker image for each service and then start all the containers. It may take a few minutes for all services to become fully operational.

You can verify that all containers are running with:
```sh
docker-compose ps
```

## API Usage

All API requests should be sent to the API Gateway on port `4004`. The gateway will route them to the appropriate service.

### Get All Patients
Retrieves a list of all patients from the database.

```sh
curl http://localhost:4004/api/patients
```

### Create a New Patient
Creates a new patient record. This triggers a gRPC call to the billing service and a Kafka event to the analytics service.

```sh
curl -X POST http://localhost:4004/api/patients \
-H "Content-Type: application/json" \
-d '{
  "name": "Sarah Connor",
  "email": "sarah.connor@email.com",
  "address": "123 Resistance Rd",
  "dateOfBirth": "1965-02-28",
  "registeredDate": "2024-07-15"
}'
```

You can check the logs for the `analytics-service` to see the consumed Kafka event:
```sh
docker-compose logs -f analytics-service
```
You should see output similar to this:
`Received Patient Event: [PatientId=..., PatientName=Sarah Connor, PatientEmail=sarah.connor@email.com ]`

### Update an Existing Patient
Updates the details of a patient identified by their UUID.

```sh
curl -X PUT http://localhost:4004/api/patients/123e4567-e89b-12d3-a456-426614174000 \
-H "Content-Type: application/json" \
-d '{
  "name": "John Doe Updated",
  "email": "john.doe.new@example.com",
  "address": "124 Main St, Springfield",
  "dateOfBirth": "1985-06-15"
}'
```
### Delete a Patient
Deletes a patient record from the database.

```sh
curl -X DELETE http://localhost:4004/api/patients/123e4567-e89b-12d3-a456-426614174001
