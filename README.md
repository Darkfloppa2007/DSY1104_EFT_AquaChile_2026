# Portal de Gestión de Reclutamiento y Evaluación Psicolaboral — AquaChile

Plataforma Full Stack desarrollada para la gestión de ofertas laborales, postulaciones con respaldo de CV y expediente, flujo de evaluación psicolaboral, agenda con Google Calendar/Meet, notificaciones por correo y asistencia orientativa con inteligencia artificial bajo revisión humana.

---

## Arquitectura del Sistema

El proyecto se organiza como monorepo en `/backend` y `/frontend`:

* **Backend (Spring Boot + JPA + MySQL):** expone la API REST, aplica validación de datos, gestiona autenticación/autorización con JWT y roles, administra el almacenamiento privado de archivos en disco, integra servicios de correo y agenda, y expone documentación interactiva en Swagger/OpenAPI.
* **Frontend (React + Vite + Bootstrap 5):** separa el portal público (consulta de vacantes y postulación) de los paneles internos protegidos (analista de reclutamiento, evaluador y jefatura), consumiendo la API mediante `fetch`.
* **Base de datos relacional (MySQL):** almacena usuarios, ofertas laborales, postulantes, postulaciones, solicitudes de evaluación, reservas/agenda y bitácora de notificaciones.

---

## Estructura del Repositorio

```text
Evaluacion_Parcial_2-/
├── backend/
│   ├── src/
│   │   ├── main/java/cl/duoc/acuachile/
│   │   │   ├── config/        # SecurityConfig, SeedDataConfig
│   │   │   ├── controller/    # Endpoints REST
│   │   │   ├── entity/        # Entidades JPA
│   │   │   ├── exception/     # Manejo global de errores HTTP
│   │   │   ├── repository/    # Repositorios Spring Data JPA
│   │   │   ├── security/      # JwtService, JwtAuthenticationFilter
│   │   │   └── service/       # Reglas de negocio, almacenamiento, IA, correo, agenda
│   │   └── test/java/         # Pruebas unitarias (JUnit 5 + Mockito) y reportes JaCoCo
│   └── pom.xml
├── frontend/
│   ├── public/
│   ├── src/
│   │   ├── components/
│   │   ├── data/
│   │   ├── hooks/
│   │   ├── pages/
│   │   ├── services/
│   │   └── utils/
│   ├── index.html
│   └── package.json
└── README.md
---
```
# Módulos y Estado Actual

1. Backend Monolítico y Persistencia — Completado: entidades relacionadas en MySQL, reglas de negocio y operaciones CRUD verificables.

2. Servicios REST y Swagger/OpenAPI — Completado: endpoints documentados con validaciones y respuestas HTTP consistentes.

3. Interfaz y Roles (Postulante, Analista, Evaluador, Jefatura) — Completado: interfaz responsive en React y Bootstrap 5 con identidad visual de AquaChile y control de acceso por rol (incluyendo vista de consulta para Jefatura sin edición de evaluaciones).

4. Portal Público y Gestión de Ofertas — Completado: creación, edición, publicación, borrador, despublicación y cierre de ofertas; búsqueda, filtros y detalle público sin sesión.Postulación y Carpetas de

5. Expediente — Completado: creación automática de carpeta privada identificada con nombre del postulante, código único y postulación, con validación de formato y tamaño de archivos.

6. Notificaciones con Resend — Completado: envío de correos de confirmación, aviso a analista y cambios de estado, validación de dominio corporativo @aquachile.cl, modo simulación sin clave y bitácora sin exponer secretos ni adjuntar CV.

7. Agenda de Evaluación (Google Calendar y Meet) — Completado: consulta, reserva y reprogramación de entrevistas con persistencia de identificador, fecha, estado y enlace Meet, más fallback/simulación cuando no hay token real.

8. Flujo Interno y Tablero de Seguimiento — Completado: gestión de solicitudes y avance de estados (Pendiente → En proceso → Finalizada) con trazabilidad de fechas, responsables y notificaciones.

9. IA Responsable de Apoyo Laboral — Completado: análisis orientativo de postulaciones con síntesis, preguntas sugeridas, puntuación orientativa, criterios, limitaciones y aviso de revisión humana obligatoria.

10. Pruebas Unitarias y Cobertura (≥85%) — Completado: suite en frontend (Vitest, 25 pruebas, cobertura global >85%) y en backend (JUnit 5 + Mockito, 62 pruebas, 86% de cobertura global de instrucciones en JaCoCo).

11. Despliegue y Demostración — Operativo en entorno local: ejecución verificada en local (http://localhost:8080 y Vite) contra MySQL.

---

# Variables de Entorno
## Verifica y ajusta los nombres exactos según application.properties / application.yml y el código del frontend.
## Backend
* SPRING_DATASOURCE_URL: URL JDBC de conexión a MySQL (ej. jdbc:mysql://localhost:3306/acuachile_reclutamiento).

* SPRING_DATASOURCE_USERNAME / SPRING_DATASOURCE_PASSWORD: credenciales de base de datos.

* APP_JWT_SECRET / APP_JWT_EXPIRATION_MS: clave secreta y vigencia de tokens JWT.

* APP_STORAGE_CV_DIR: directorio base privado para CVs y documentos de expediente.

* APP_MAIL_RESEND_API_KEY, APP_MAIL_FROM, APP_MAIL_ANALISTA_NOTIFICACION, APP_MAIL_DOMINIO_INTERNO, APP_MAIL_SIMULAR_SI_SIN_KEY: configuración de Resend y simulación.

* APP_GOOGLE_CALENDAR_ACCESS_TOKEN, APP_GOOGLE_CALENDAR_CALENDAR_ID, APP_GOOGLE_CALENDAR_ZONA_HORARIA: configuración de Google Calendar / Meet.

## Frontend
* VITE_API_URL (o URL base configurada en src/services/api.js): dirección base del backend (http://localhost:8080).

# IA Responsable: Alcance, Sesgos y Limitaciones
* ### Función y criterios: entrega puntuación orientativa, nivel de adecuación, resumen de antecedentes y preguntas sugeridas a partir de metadatos de la postulación, requisitos/funciones del cargo y origen del postulante.

* ### Sesgos y limitaciones: una puntuación heurística o basada en texto/metadatos puede verse afectada por redacción incompleta de ofertas, vacantes sin requisitos cargados o diferencias entre postulación interna y externa; no evalúa competencias conductuales profundas ni contexto real de entrevista.

* ### Revisión humana obligatoria: el sistema no realiza descarte ni contratación automática; toda decisión recae en el equipo responsable.

# Migración Futura a Microsoft Entra ID e Infraestructura Privada

* ### Autenticación corporativa: en esta etapa se emplea autenticación JWT y validación/simulación de dominio corporativo @aquachile.cl para pruebas. Para integrar Microsoft Entra ID, se reemplazará/complementará el emisor de identidad por OIDC/OAuth 2.0 validando tokens JWT emitidos por el tenant de AquaChile y mapeando claims o grupos corporativos a los roles internos (ANALISTA_RECLUTAMIENTO, EVALUADOR, JEFATURA).

* ### Almacenamiento y red: los archivos locales (./storage/cvs o ruta configurada) pueden migrar a almacenamiento privado en nube (con URLs firmadas o acceso autenticado por backend), manteniendo la base de datos en red privada y secretos en gestor de variables/vault.

# Mejoras Incorporadas desde EA3

* ### Consolidación de flujos de postulación, expediente documental, notificaciones Resend y agenda Calendar/Meet.

* ### Refinamiento de control de acceso por roles y separación de vistas públicas vs. internas.

* ### Incorporación de asistencia de IA orientativa con revisión humana explícita.

* ### Ampliación de pruebas unitarias en frontend y backend para superar el umbral del 85% de cobertura.

# Plan de Mantenimiento y Actualización de Seguridad
* ### Rotación de credenciales: rotar periódicamente secretos JWT, claves de API (Resend, Google Calendar) y claves de base de datos; nunca subir .env o secretos al repositorio.

* ### Actualización de dependencias: revisar periódicamente parches de seguridad en Spring Boot, dependencias de Maven y paquetes npm (npm audit), ejecutando la suite de pruebas tras cada actualización.

* ### Resguardo y respaldo: realizar respaldos periódicos de MySQL y del directorio/contenedor de expedientes, restringiendo el acceso directo a archivos sensibles.

# Ejecución y Pruebas en Entorno Local
#### Backend (Spring Boot + JaCoCo)
* cd backend
* .\mvnw.cmd spring-boot:run
* .\mvnw.cmd test
* El reporte HTML de JaCoCo se genera en backend/target/site/jacoco/index.html.

#### Frontend (React + Vite + Vitest)
* cd frontend
* npm install
* npm run dev
* npm test
