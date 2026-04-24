# 💳 Payment Service

Escoge tu idioma / Choose your language:

<details>
<summary><b>🇪🇸 Español</b></summary>

## Resumen

**Payment Service** gestiona el ciclo de vida completo de las suscripciones de los jugadores — desde la creación de sesiones de pago con Stripe hasta la activación, cancelación y bloqueo de planes. Cuando un torneo FREE finaliza, el servicio bloquea automáticamente la suscripción del organizador vía RabbitMQ, impidiendo que cree nuevos torneos hasta que actualice su plan.

\---

## Planes

|Plan|Torneos activos|Jugadores por torneo|Precio|
|-|-|-|-|
|**FREE**|1|8|Gratis|
|**PRO**|5|32|$9.99/mes|
|**MAX**|Ilimitados|Ilimitados|$29.99/mes|

\---

## Stack Tecnológico

|Capa|Tecnología|
|-|-|
|Lenguaje|Java 17|
|Framework|Spring Boot 4.0.6|
|Base de Datos|PostgreSQL (vía Railway)|
|ORM|Hibernate / Spring Data JPA|
|Pagos|Stripe Java SDK 25.3.0|
|Mensajería|RabbitMQ (vía CloudAMQP)|
|Seguridad|Spring Security + JWT|
|Documentación|SpringDoc OpenAPI (Swagger UI)|
|Build Tool|Gradle|
|Utilidades|Lombok, Slf4j|

\---

## Arquitectura

```
Cliente
    │
    ▼
PaymentController
    │
    ├── POST /subscriptions/free ──► SubscriptionService ──► PostgreSQL
    ├── POST /subscriptions/checkout ──► Stripe Checkout Session
    ├── POST /webhook ──► Stripe Event ──► activateSubscription
    └── GET  /subscriptions/{playerId}
                │
                ▼
        PaymentEventPublisher
                │
          RabbitMQ Exchange
    ┌──────────┴──────────────────┐
subscription.activated    subscription.blocked
subscription.cancelled

RabbitMQ (listener)
    │
tournament.finished ──► TournamentEventListener ──► blockSubscription
```

### Flujo de Pago

```
Usuario solicita checkout PRO/MAX
        │
        ▼
Stripe crea sesión de pago
        │
        ▼
Usuario completa el pago en Stripe
        │
        ▼
Stripe envía webhook checkout.session.completed
        │
        ▼
payment-service activa la suscripción
        │
        ▼
Evento SUBSCRIPTION\_ACTIVATED publicado a RabbitMQ
```

### Flujo de Bloqueo FREE

```
tournament-service publica TOURNAMENT\_FINISHED
        │
        ▼
TournamentEventListener recibe el evento
        │
        ▼
SubscriptionService bloquea la suscripción
        │
        ▼
Evento SUBSCRIPTION\_BLOCKED publicado a RabbitMQ
        │
        ▼
player-service actualiza el estado del jugador
```

\---

## Primeros Pasos

### Requisitos

* Java 17+
* Gradle
* Base de datos PostgreSQL
* Instancia de RabbitMQ
* Cuenta de Stripe (modo test gratuito)
* Stripe CLI para webhooks locales

### Ejecución local

1. Clonar el repositorio:

```bash
git clone https://github.com/NicoVelasco96/Payment-Service.git
cd Payment-Service
```

2. Instalar y autenticar Stripe CLI:

```bash
stripe login
stripe listen --forward-to localhost:8084/api/payments/webhook
```

3. Configurar las variables de entorno (ver sección correspondiente).
4. Ejecutar la aplicación:

```bash
./gradlew bootRun
```

5. Acceder a Swagger UI en:

```
http://localhost:8084/api/docs
```

\---

## Variables de Entorno

|Variable|Descripción|Ejemplo|
|-|-|-|
|`SPRING\_DATASOURCE\_URL`|URL JDBC de PostgreSQL|`jdbc:postgresql://host:port/db`|
|`SPRING\_DATASOURCE\_USERNAME`|Usuario de la base de datos|`postgres`|
|`SPRING\_DATASOURCE\_PASSWORD`|Contraseña de la base de datos|`tupassword`|
|`RABBITMQ\_HOST`|Host de RabbitMQ|`stingray.rmq.cloudamqp.com`|
|`RABBITMQ\_PORT`|Puerto de RabbitMQ (5671 para SSL)|`5671`|
|`RABBITMQ\_USERNAME`|Usuario de RabbitMQ|`fnzrdgdf`|
|`RABBITMQ\_PASSWORD`|Contraseña de RabbitMQ|`tupassword`|
|`RABBITMQ\_VHOST`|Virtual host de RabbitMQ|`fnzrdgdf`|
|`RABBITMQ\_SSL`|Habilitar SSL para RabbitMQ|`true`|
|`JWT\_SECRET`|Clave secreta para validar tokens JWT|`tu\_secret`|
|`STRIPE\_SECRET\_KEY`|Clave secreta de Stripe|`sk\_test\_...`|
|`STRIPE\_WEBHOOK\_SECRET`|Clave secreta del webhook de Stripe|`whsec\_...`|
|`STRIPE\_PRICE\_ID\_PRO`|Price ID del plan PRO en Stripe|`price\_...`|
|`STRIPE\_PRICE\_ID\_MAX`|Price ID del plan MAX en Stripe|`price\_...`|
|`STRIPE\_SUCCESS\_URL`|URL de redirección tras pago exitoso|`http://localhost:8084/api/payments/success`|
|`STRIPE\_CANCEL\_URL`|URL de redirección tras cancelación|`http://localhost:8084/api/payments/cancel`|

> ⚠️ Nunca subas credenciales reales al repositorio. Siempre usá variables de entorno.

\---

## Endpoints

URL Base: `http://localhost:8084`

|Método|Endpoint|Descripción|Auth|
|-|-|-|-|
|`POST`|`/api/payments/subscriptions/free`|Crear suscripción FREE para un player|✅|
|`GET`|`/api/payments/subscriptions/{playerId}`|Obtener suscripción de un player|✅|
|`POST`|`/api/payments/subscriptions/checkout`|Crear sesión de pago en Stripe|✅|
|`POST`|`/api/payments/subscriptions/{playerId}/cancel`|Cancelar suscripción|✅|
|`POST`|`/api/payments/webhook`|Receptor de eventos de Stripe|❌|

### Ejemplo: Crear Checkout PRO

```json
POST /api/payments/subscriptions/checkout
{
  "playerId": 1,
  "plan": "PRO"
}
```

### Ejemplo: Respuesta

```json
{
  "checkoutUrl": "https://checkout.stripe.com/c/pay/...",
  "sessionId": "cs\_test\_..."
}
```

### Tarjeta de prueba Stripe

|Campo|Valor|
|-|-|
|Número|`4242 4242 4242 4242`|
|Vencimiento|Cualquier fecha futura|
|CVC|Cualquier 3 dígitos|

\---

## Estructura del Proyecto

```
src/main/java/com/tournament/payment/
├── config/
│   ├── AppConfig.java                  # Configuración OpenAPI
│   └── RabbitMQConfig.java             # Exchange, colas y bindings
├── controller/
│   └── PaymentController.java          # Endpoints REST y webhook
├── dto/
│   └── PaymentDTO.java                 # DTOs de request/response
├── messaging/
│   ├── PaymentEventPublisher.java      # Publicador de eventos RabbitMQ
│   └── TournamentEventListener.java    # Listener de eventos del tournament-service
├── model/
│   ├── Subscription.java               # Entidad suscripción
│   ├── SubscriptionPlan.java           # Enum FREE | PRO | MAX
│   └── SubscriptionStatus.java         # Enum ACTIVE | BLOCKED | CANCELLED | PENDING
├── repository/
│   └── ISubscriptionRepository.java
├── security/
│   ├── JWTService.java                 # Validación de tokens JWT
│   └── SecurityConfig.java             # Configuración Spring Security
├── service/
│   ├── ISubscriptionService.java
│   └── SubscriptionService.java        # Lógica de negocio + integración Stripe
└── PaymentServiceApplication.java
```

</details>

\---

<details>
<summary><b>🇺🇸 English</b></summary>

## Overview

**Payment Service** manages the complete subscription lifecycle for players — from creating Stripe checkout sessions to activating, cancelling, and blocking plans. When a FREE tournament finishes, the service automatically blocks the organizer's subscription via RabbitMQ, preventing them from creating new tournaments until they upgrade their plan.

\---

## Plans

|Plan|Active Tournaments|Players per Tournament|Price|
|-|-|-|-|
|**FREE**|1|8|Free|
|**PRO**|5|32|$9.99/month|
|**MAX**|Unlimited|Unlimited|$29.99/month|

\---

## Tech Stack

|Layer|Technology|
|-|-|
|Language|Java 17|
|Framework|Spring Boot 4.0.6|
|Database|PostgreSQL (via Railway)|
|ORM|Hibernate / Spring Data JPA|
|Payments|Stripe Java SDK 25.3.0|
|Messaging|RabbitMQ (via CloudAMQP)|
|Security|Spring Security + JWT|
|Documentation|SpringDoc OpenAPI (Swagger UI)|
|Build Tool|Gradle|
|Utilities|Lombok, Slf4j|

\---

## Getting Started

### Prerequisites

* Java 17+
* Gradle
* PostgreSQL database
* RabbitMQ instance
* Stripe account (free test mode)
* Stripe CLI for local webhooks

### Run locally

1. Clone the repository:

```bash
git clone https://github.com/NicoVelasco96/Payment-Service.git
cd Payment-Service
```

2. Install and authenticate Stripe CLI:

```bash
stripe login
stripe listen --forward-to localhost:8084/api/payments/webhook
```

3. Set the required environment variables (see below).
4. Run the application:

```bash
./gradlew bootRun
```

5. Access Swagger UI at:

```
http://localhost:8084/api/docs
```

\---

## Environment Variables

|Variable|Description|Example|
|-|-|-|
|`SPRING\_DATASOURCE\_URL`|PostgreSQL JDBC URL|`jdbc:postgresql://host:port/db`|
|`SPRING\_DATASOURCE\_USERNAME`|Database username|`postgres`|
|`SPRING\_DATASOURCE\_PASSWORD`|Database password|`yourpassword`|
|`RABBITMQ\_HOST`|RabbitMQ host|`stingray.rmq.cloudamqp.com`|
|`RABBITMQ\_PORT`|RabbitMQ port (5671 for SSL)|`5671`|
|`RABBITMQ\_USERNAME`|RabbitMQ username|`fnzrdgdf`|
|`RABBITMQ\_PASSWORD`|RabbitMQ password|`yourpassword`|
|`RABBITMQ\_VHOST`|RabbitMQ virtual host|`fnzrdgdf`|
|`RABBITMQ\_SSL`|Enable SSL for RabbitMQ|`true`|
|`JWT\_SECRET`|Secret key for JWT validation|`your\_secret`|
|`STRIPE\_SECRET\_KEY`|Stripe secret key|`sk\_test\_...`|
|`STRIPE\_WEBHOOK\_SECRET`|Stripe webhook secret|`whsec\_...`|
|`STRIPE\_PRICE\_ID\_PRO`|Stripe Price ID for PRO plan|`price\_...`|
|`STRIPE\_PRICE\_ID\_MAX`|Stripe Price ID for MAX plan|`price\_...`|
|`STRIPE\_SUCCESS\_URL`|Redirect URL after successful payment|`http://localhost:8084/api/payments/success`|
|`STRIPE\_CANCEL\_URL`|Redirect URL after cancellation|`http://localhost:8084/api/payments/cancel`|

> ⚠️ Never commit credentials to the repository. Always use environment variables.

\---

## API Endpoints

Base URL: `http://localhost:8084`

|Method|Endpoint|Description|Auth|
|-|-|-|-|
|`POST`|`/api/payments/subscriptions/free`|Create FREE subscription for a player|✅|
|`GET`|`/api/payments/subscriptions/{playerId}`|Get player subscription|✅|
|`POST`|`/api/payments/subscriptions/checkout`|Create Stripe checkout session|✅|
|`POST`|`/api/payments/subscriptions/{playerId}/cancel`|Cancel subscription|✅|
|`POST`|`/api/payments/webhook`|Stripe webhook receiver|❌|

### Example: Create PRO Checkout

```json
POST /api/payments/subscriptions/checkout
{
  "playerId": 1,
  "plan": "PRO"
}
```

### Stripe Test Card

|Field|Value|
|-|-|
|Number|`4242 4242 4242 4242`|
|Expiry|Any future date|
|CVC|Any 3 digits|

\---

## Project Structure

```
src/main/java/com/tournament/payment/
├── config/
│   ├── AppConfig.java                  # OpenAPI configuration
│   └── RabbitMQConfig.java             # Exchange, queues and bindings
├── controller/
│   └── PaymentController.java          # REST endpoints and webhook
├── dto/
│   └── PaymentDTO.java                 # Request/Response DTOs
├── messaging/
│   ├── PaymentEventPublisher.java      # RabbitMQ event publisher
│   └── TournamentEventListener.java    # Tournament event listener
├── model/
│   ├── Subscription.java               # Subscription entity
│   ├── SubscriptionPlan.java           # Enum FREE | PRO | MAX
│   └── SubscriptionStatus.java         # Enum ACTIVE | BLOCKED | CANCELLED | PENDING
├── repository/
│   └── ISubscriptionRepository.java
├── security/
│   ├── JWTService.java                 # JWT token validation
│   └── SecurityConfig.java             # Spring Security configuration
├── service/
│   ├── ISubscriptionService.java
│   └── SubscriptionService.java        # Business logic + Stripe integration
└── PaymentServiceApplication.java
```

</details>

\---

## 📜 Licencia / License

Este proyecto es parte de un portafolio personal. / This project is part of a personal portfolio.

